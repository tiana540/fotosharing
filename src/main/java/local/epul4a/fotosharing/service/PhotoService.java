package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class PhotoService {

    private final PhotoRepository photoRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CommentaireRepository commentaireRepository;
    private final FileStorageService fileStorageService;

    public PhotoService(PhotoRepository photoRepository,
                        UtilisateurRepository utilisateurRepository,
                        CommentaireRepository commentaireRepository,
                        FileStorageService fileStorageService) {
        this.photoRepository = photoRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.commentaireRepository = commentaireRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public Photo uploadPhoto(MultipartFile file, String title, String description, Visibility visibility, String username) {
        Utilisateur owner = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        StoredFileResult stored = fileStorageService.store(file);

        try {
            Photo photo = new Photo();
            photo.setTitle((title == null || title.isBlank()) ? "Sans titre" : title.trim());
            photo.setDescription(description != null ? description.trim() : null);
            photo.setOriginalFilename(file.getOriginalFilename());
            photo.setStorageFilename(stored.storageFilename());
            photo.setThumbnailFilename(stored.thumbnailFilename());
            photo.setContentType(stored.contentType());
            photo.setSizeBytes(stored.sizeBytes());
            photo.setVisibility(visibility != null ? visibility : Visibility.PRIVATE);
            photo.setOwner(owner);
            return photoRepository.save(photo);
        } catch (RuntimeException e) {
            // Rollback manuel des fichiers si l'insertion SQL échoue
            fileStorageService.deleteQuietly(stored.storageFilename());
            fileStorageService.deleteQuietly(stored.thumbnailFilename());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Page<Photo> getUserPhotos(String username, Pageable pageable) {
        Utilisateur user = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        return photoRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId(), pageable);
    }

    @Transactional(readOnly = true)
    public Page<Photo> getSharedPhotos(String username, Pageable pageable) {
        Utilisateur user = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        return photoRepository.findSharedWithUser(user.getId(), pageable);
    }

    @Transactional(readOnly = true)
    public Page<Photo> getPublicPhotos(Pageable pageable) {
        return photoRepository.findByVisibilityOrderByCreatedAtDesc(Visibility.PUBLIC, pageable);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@securityService.canViewPhoto(authentication, #photoId)")
    public Photo getPhotoDetails(Long photoId) {
        Photo photo = photoRepository.findWithOwnerById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));

        // Si la photo est publique, on l'autorise directement en lecture
        if (photo.getVisibility() == Visibility.PUBLIC) {
            return photo;
        }

        // Sinon, on laisse Spring Security / @PreAuthorize gérer les droits pour les utilisateurs connectés
        Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser")) {
            throw new org.springframework.security.access.AccessDeniedException("Accès refusé");
        }

        return photo;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@securityService.canViewPhoto(authentication, #photoId)")
    public BinaryFile loadPhotoBinary(Long photoId, boolean thumbnail) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));

        if (thumbnail && photo.getThumbnailFilename() != null) {
            return new BinaryFile(
                    fileStorageService.loadAsResource(photo.getThumbnailFilename()),
                    "image/jpeg"
            );
        }
        return new BinaryFile(
                fileStorageService.loadAsResource(photo.getStorageFilename()),
                photo.getContentType()
        );
    }

    @PreAuthorize("@securityService.canEdit(authentication, #photoId)")
    @Transactional
    public void updateMetadata(Long photoId, String title, String description) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));
        if (title != null && !title.isBlank()) {
            photo.setTitle(title.trim());
        }
        photo.setDescription(description != null ? description.trim() : null);
        photoRepository.save(photo);
    }

    @PreAuthorize("@securityService.canChangeVisibility(authentication, #photoId)")
    @Transactional
    public void changeVisibility(Long photoId, Visibility newVisibility, String username) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));
        Utilisateur actor = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        // Un MODERATOR non propriétaire ne peut que repasser en PRIVATE
        if (!photo.getOwner().getId().equals(actor.getId()) && actor.getRole() == Role.MODERATOR) {
            if (newVisibility != Visibility.PRIVATE) {
                throw new IllegalArgumentException("Un modérateur ne peut que repasser une photo en visibilité privée.");
            }
        }
        photo.setVisibility(newVisibility);
        photoRepository.save(photo);
    }

    @PreAuthorize("@securityService.canDelete(authentication, #photoId)")
    @Transactional
    public void deletePhoto(Long photoId) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));

        String storageFile = photo.getStorageFilename();
        String thumbFile = photo.getThumbnailFilename();

        photoRepository.delete(photo);
        photoRepository.flush();

        // Suppression physique après validation de la suppression en base
        fileStorageService.deleteQuietly(storageFile);
        fileStorageService.deleteQuietly(thumbFile);
    }

    @PreAuthorize("@securityService.canComment(authentication, #photoId)")
    @Transactional
    public void addComment(Long photoId, String text, String username) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Le commentaire ne peut pas être vide.");
        }
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));
        Utilisateur author = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        Commentaire c = new Commentaire();
        c.setText(text.trim());
        c.setPhoto(photo);
        c.setAuthor(author);
        commentaireRepository.save(c);
    }

    @PreAuthorize("@securityService.canDeleteComment(authentication, #commentId)")
    @Transactional
    public void deleteComment(Long commentId) {
        commentaireRepository.deleteById(commentId);
    }

    /** Suppression complète d'un utilisateur et nettoyage de ses fichiers orphelins sur disque. */
    @Transactional
    public void deleteUserAndFiles(Long userId) {
        Utilisateur user = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        List<Photo> userPhotos = photoRepository.findAllByOwnerId(userId);
        List<String> filesToDelete = userPhotos.stream()
                .flatMap(p -> java.util.stream.Stream.of(p.getStorageFilename(), p.getThumbnailFilename()))
                .filter(java.util.Objects::nonNull)
                .toList();

        utilisateurRepository.delete(user);
        utilisateurRepository.flush();

        filesToDelete.forEach(fileStorageService::deleteQuietly);
    }

    public record BinaryFile(Resource resource, String contentType) {}

    @Transactional(readOnly = true)
    public Page<Photo> searchPhotos(String keyword, Long albumId, String tab, String username, Pageable pageable) {
        String searchKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;

        if (albumId != null) {
            return photoRepository.findByAlbumIdAndTitleContaining(albumId, searchKeyword, pageable);
        }

        if ("public".equals(tab) || username == null) {
            if (searchKeyword == null) {
                return photoRepository.findByVisibilityOrderByCreatedAtDesc(Visibility.PUBLIC, pageable);
            }
            return photoRepository.findByVisibilityAndTitleContainingIgnoreCase(Visibility.PUBLIC, searchKeyword, pageable);
        } else {
            Utilisateur user = utilisateurRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
            if (searchKeyword == null) {
                return photoRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId(), pageable);
            }
            return photoRepository.findByOwnerIdAndTitleContainingIgnoreCase(user.getId(), searchKeyword, pageable);
        }
    }
}