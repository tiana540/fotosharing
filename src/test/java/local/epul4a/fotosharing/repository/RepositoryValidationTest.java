package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoryValidationTest {

    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private PhotoRepository photoRepository;
    @Autowired private AlbumRepository albumRepository;
    @Autowired private PartageRepository partageRepository;
    @Autowired private CommentaireRepository commentaireRepository;

    @Test
    void shouldPersistAndQueryAllEntitiesWithMariaDb() {
        // 1. Utilisateurs
        Utilisateur alice = new Utilisateur();
        alice.setUsername("alice_test");
        alice.setEmail("alice@test.fr");
        alice.setPasswordHash("$2a$10$dummyhashfortesting12345678901234567890123456");
        alice.setRole(Role.USER);
        alice = utilisateurRepository.save(alice);

        Utilisateur bob = new Utilisateur();
        bob.setUsername("bob_test");
        bob.setEmail("bob@test.fr");
        bob.setPasswordHash("$2a$10$dummyhashfortesting12345678901234567890123456");
        bob = utilisateurRepository.save(bob);

        // 2. Photo
        Photo photo = new Photo();
        photo.setTitle("Coucher de soleil");
        photo.setOriginalFilename("sunset.jpg");
        photo.setStorageFilename("uuid-sunset.jpg");
        photo.setThumbnailFilename("uuid-thumb-sunset.jpg");
        photo.setContentType("image/jpeg");
        photo.setSizeBytes(204800L);
        photo.setVisibility(Visibility.PRIVATE);
        photo.setOwner(alice);
        photo = photoRepository.save(photo);

        // 3. Album & liaison album_photo
        Album album = new Album();
        album.setName("Vacances");
        album.setOwner(alice);
        album.getPhotos().add(photo);
        album = albumRepository.save(album);

        // 4. Partage
        Partage partage = new Partage();
        partage.setPhoto(photo);
        partage.setUser(bob);
        partage.setPermissionLevel(PermissionLevel.COMMENT);
        partageRepository.save(partage);

        // 5. Commentaire
        Commentaire comm = new Commentaire();
        comm.setText("Super photo !");
        comm.setPhoto(photo);
        comm.setAuthor(bob);
        commentaireRepository.save(comm);

        // Vérifications des requêtes paginées et EntityGraph
        assertThat(photoRepository.findByOwnerIdOrderByCreatedAtDesc(alice.getId(), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(photoRepository.findSharedWithUser(bob.getId(), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(partageRepository.findByPhotoIdAndUserId(photo.getId(), bob.getId())).isPresent();
        assertThat(commentaireRepository.findByPhotoIdOrderByCreatedAtDesc(photo.getId(), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(albumRepository.findWithPhotosById(album.getId())).isPresent();
    }
}