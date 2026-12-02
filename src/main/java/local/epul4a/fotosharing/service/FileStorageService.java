package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.config.StorageProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final int MAX_IMAGE_DIMENSION = 8000;
    private static final int THUMBNAIL_WIDTH = 300;

    private final Path root;

    public FileStorageService(StorageProperties properties) {
        this.root = Path.of(properties.location()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new StorageException("Impossible d'initialiser le dossier de stockage : " + root, e);
        }
    }

    public StoredFileResult store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new StorageException("Aucun fichier sélectionné.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new StorageException("Impossible de lire le fichier envoyé.", e);
        }

        DetectedType detected = detectRealType(bytes);
        validateDimensions(bytes);

        String baseUuid = UUID.randomUUID().toString();
        String storageFilename = baseUuid + "." + detected.extension();
        Path targetPath = resolveInside(storageFilename);

        try {
            Files.write(targetPath, bytes);
        } catch (IOException e) {
            throw new StorageException("Erreur lors de l'enregistrement de l'image.", e);
        }

        String thumbnailFilename = generateThumbnail(bytes, baseUuid);

        return new StoredFileResult(
                storageFilename,
                thumbnailFilename,
                detected.mimeType(),
                bytes.length
        );
    }

    public Resource loadAsResource(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new ResourceNotFoundException("Fichier introuvable.");
        }
        Path file = resolveInside(filename);
        if (!Files.isRegularFile(file)) {
            throw new ResourceNotFoundException("Fichier introuvable sur le disque.");
        }
        return new FileSystemResource(file);
    }

    public void deleteQuietly(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            Path file = resolveInside(filename);
            Files.deleteIfExists(file);
        } catch (Exception ignored) {
            // Journaliser en production si nécessaire sans bloquer le reste
        }
    }

    private DetectedType detectRealType(byte[] h) {
        // PNG : 89 50 4E 47 0D 0A 1A 0A
        if (h.length >= 8
                && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return new DetectedType("image/png", "png");
        }
        // JPEG : FF D8 FF
        if (h.length >= 3
                && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return new DetectedType("image/jpeg", "jpg");
        }
        // GIF : GIF87a ou GIF89a
        if (h.length >= 6
                && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8'
                && (h[4] == '7' || h[4] == '9') && h[5] == 'a') {
            return new DetectedType("image/gif", "gif");
        }
        // WEBP : RIFF....WEBP
        if (h.length >= 12
                && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return new DetectedType("image/webp", "webp");
        }

        throw new StorageException("Format non autorisé. Seuls les fichiers JPEG, PNG, GIF et WebP authentiques sont acceptés.");
    }

    private void validateDimensions(byte[] bytes) {
        try (InputStream in = new ByteArrayInputStream(bytes);
             ImageInputStream iis = ImageIO.createImageInputStream(in)) {
            if (iis == null) {
                throw new StorageException("Fichier image corrompu ou illisible.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new StorageException("Format d'image non supporté par le décodeur.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION) {
                    throw new StorageException("Dimensions de l'image invalides (maximum " + MAX_IMAGE_DIMENSION + "x" + MAX_IMAGE_DIMENSION + " px).");
                }
            } finally {
                reader.dispose();
            }
        } catch (StorageException e) {
            throw e;
        } catch (IOException e) {
            throw new StorageException("Impossible d'analyser les dimensions de l'image.", e);
        }
    }

    private String generateThumbnail(byte[] bytes, String baseUuid) {
        try (InputStream in = new ByteArrayInputStream(bytes)) {
            BufferedImage original = ImageIO.read(in);
            if (original == null) {
                return null; // Ex. WebP si aucun plugin ImageIO WebP n'est présent : fallback sur l'image principale
            }
            int origW = original.getWidth();
            int origH = original.getHeight();
            int targetW = Math.min(THUMBNAIL_WIDTH, origW);
            int targetH = Math.max(1, (int) Math.round((double) origH * targetW / origW));

            BufferedImage resized = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = resized.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, targetW, targetH);
            g.drawImage(original, 0, 0, targetW, targetH, null);
            g.dispose();

            String thumbFilename = "thumb_" + baseUuid + ".jpg";
            Path thumbPath = resolveInside(thumbFilename);
            ImageIO.write(resized, "jpg", thumbPath.toFile());
            return thumbFilename;
        } catch (IOException e) {
            return null;
        }
    }

    private Path resolveInside(String filename) {
        try {
            Path path = root.resolve(filename).normalize();
            if (!path.startsWith(root) || path.equals(root)) {
                throw new ResourceNotFoundException("Chemin de fichier invalide.");
            }
            return path;
        } catch (InvalidPathException e) {
            throw new ResourceNotFoundException("Nom de fichier invalide.");
        }
    }

    private record DetectedType(String mimeType, String extension) {}
}