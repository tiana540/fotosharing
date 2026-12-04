package local.epul4a.fotosharing.config;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import local.epul4a.fotosharing.service.FileStorageService;
import local.epul4a.fotosharing.service.StoredFileResult;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

@Component
@Order(2)
public class DataSeeder implements CommandLineRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final PhotoRepository photoRepository;
    private final AlbumRepository albumRepository;
    private final PartageRepository partageRepository;
    private final CommentaireRepository commentaireRepository;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UtilisateurRepository utilisateurRepository,
                      PhotoRepository photoRepository,
                      AlbumRepository albumRepository,
                      PartageRepository partageRepository,
                      CommentaireRepository commentaireRepository,
                      FileStorageService fileStorageService,
                      PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.photoRepository = photoRepository;
        this.albumRepository = albumRepository;
        this.partageRepository = partageRepository;
        this.commentaireRepository = commentaireRepository;
        this.fileStorageService = fileStorageService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (utilisateurRepository.existsByUsername("alice")) {
            return; // Jeu de données déjà présent
        }

        String defaultHash = passwordEncoder.encode("User1234!");

        Utilisateur alice = createUser("alice", "alice@fotosharing.local", defaultHash, Role.USER);
        Utilisateur bob = createUser("bob", "bob@fotosharing.local", defaultHash, Role.USER);
        Utilisateur modo = createUser("modo", "modo@fotosharing.local", defaultHash, Role.MODERATOR);

        Photo p1 = saveSamplePhoto(alice, "Paysage d'hiver", "Montagnes enneigées", Visibility.PUBLIC, new Color(41, 128, 185));
        Photo p2 = saveSamplePhoto(alice, "Photo privée famille", "Souvenir privé", Visibility.PRIVATE, new Color(39, 174, 96));
        Photo p3 = saveSamplePhoto(bob, "Architecture urbaine", "Reflet sur verre", Visibility.PUBLIC, new Color(142, 68, 173));

        Album albumAlice = new Album();
        albumAlice.setName("Sélection d'Alice");
        albumAlice.setDescription("Mes photos favorites");
        albumAlice.setOwner(alice);
        albumAlice.getPhotos().add(p1);
        albumAlice.getPhotos().add(p2);
        albumRepository.save(albumAlice);

        Partage partageBob = new Partage();
        partageBob.setPhoto(p2);
        partageBob.setUser(bob);
        partageBob.setPermissionLevel(PermissionLevel.COMMENT);
        partageRepository.save(partageBob);

        Commentaire c1 = new Commentaire();
        c1.setText("Superbe lumière sur ce paysage !");
        c1.setPhoto(p1);
        c1.setAuthor(bob);
        commentaireRepository.save(c1);

        Commentaire c2 = new Commentaire();
        c2.setText("Vérification modération OK.");
        c2.setPhoto(p3);
        c2.setAuthor(modo);
        commentaireRepository.save(c2);
    }

    private record ByteArrayMultipartFile(String name, String originalFilename,
                                          String contentType, byte[] content) implements MultipartFile {
        @Override public String getName() { return name; }
        @Override public String getOriginalFilename() { return originalFilename; }
        @Override public String getContentType() { return contentType; }
        @Override public boolean isEmpty() { return content == null || content.length == 0; }
        @Override public long getSize() { return content.length; }
        @Override public byte[] getBytes() { return content; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(content); }
        @Override public void transferTo(File dest) throws IOException { Files.write(dest.toPath(), content); }
    }

    private Utilisateur createUser(String username, String email, String hash, Role role) {
        Utilisateur u = new Utilisateur();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(hash);
        u.setRole(role);
        u.setEnabled(true);
        return utilisateurRepository.save(u);
    }

    private Photo saveSamplePhoto(Utilisateur owner, String title, String description,
                                  Visibility visibility, Color color) throws IOException {
        byte[] pngBytes = createPngBytes(600, 400, color);
        MultipartFile file = new ByteArrayMultipartFile("file", "sample.png", "image/png", pngBytes);
        StoredFileResult stored = fileStorageService.store(file);

        Photo photo = new Photo();
        photo.setTitle(title);
        photo.setDescription(description);
        photo.setOriginalFilename("sample.png");
        photo.setStorageFilename(stored.storageFilename());
        photo.setThumbnailFilename(stored.thumbnailFilename());
        photo.setContentType(stored.contentType());
        photo.setSizeBytes(stored.sizeBytes());
        photo.setVisibility(visibility);
        photo.setOwner(owner);
        return photoRepository.save(photo);
    }

    private byte[] createPngBytes(int width, int height, Color bg) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(bg);
        g.fillRect(0, 0, width, height);
        g.setColor(Color.WHITE);
        g.drawString("FotoSharing Demo", 30, 50);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }
}