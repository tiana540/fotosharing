package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service("securityService")
@Transactional(readOnly = true)
public class SecurityService {

    private final UtilisateurRepository utilisateurRepository;
    private final PhotoRepository photoRepository;
    private final PartageRepository partageRepository;
    private final CommentaireRepository commentaireRepository;
    private final AlbumRepository albumRepository;

    public SecurityService(UtilisateurRepository utilisateurRepository,
                           PhotoRepository photoRepository,
                           PartageRepository partageRepository,
                           CommentaireRepository commentaireRepository,
                           AlbumRepository albumRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.photoRepository = photoRepository;
        this.partageRepository = partageRepository;
        this.commentaireRepository = commentaireRepository;
        this.albumRepository = albumRepository;
    }

    public boolean canViewPhoto(Authentication auth, Long photoId) {


        Photo photo = photoRepository.findById(photoId).orElse(null);
        if (photo == null) return false;
        // Si la photo est publique, tout le monde (même non connecté) peut la voir
        if (photo.getVisibility() == Visibility.PUBLIC) {
            return true;
        }
        //  Pour les photos non publiques, on exige un utilisateur connecté
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        if (isOwner(photo, user)) return true;
        if (photo.getVisibility() == Visibility.PUBLIC) return true;

        return partageRepository.findByPhotoIdAndUserId(photoId, user.getId()).isPresent();
    }

    public boolean canComment(Authentication auth, Long photoId) {
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        Photo photo = photoRepository.findById(photoId).orElse(null);
        if (photo == null) return false;

        if (isOwner(photo, user)) return true;

        return partageRepository.findByPhotoIdAndUserId(photoId, user.getId())
                .map(p -> p.getPermissionLevel() == PermissionLevel.COMMENT
                        || p.getPermissionLevel() == PermissionLevel.ADMIN)
                .orElse(false);
    }

    public boolean canEdit(Authentication auth, Long photoId) {
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        Photo photo = photoRepository.findById(photoId).orElse(null);
        if (photo == null) return false;

        if (isOwner(photo, user)) return true;

        return partageRepository.findByPhotoIdAndUserId(photoId, user.getId())
                .map(p -> p.getPermissionLevel() == PermissionLevel.ADMIN)
                .orElse(false);
    }

    public boolean canManageShares(Authentication auth, Long photoId) {
        return canEdit(auth, photoId);
    }

    public boolean canChangeVisibility(Authentication auth, Long photoId) {
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        Photo photo = photoRepository.findById(photoId).orElse(null);
        if (photo == null) return false;

        if (isOwner(photo, user)) return true;

        // MODERATOR peut repasser une photo PUBLIC en PRIVATE
        return user.getRole() == Role.MODERATOR && photo.getVisibility() == Visibility.PUBLIC;
    }

    public boolean canDelete(Authentication auth, Long photoId) {
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        Photo photo = photoRepository.findById(photoId).orElse(null);
        if (photo == null) return false;

        return isOwner(photo, user);
    }

    public boolean canDeleteComment(Authentication auth, Long commentId) {
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        Commentaire comment = commentaireRepository.findById(commentId).orElse(null);
        if (comment == null) return false;

        // Auteur du commentaire, propriétaire de la photo ou MODERATOR
        return comment.getAuthor().getId().equals(user.getId())
                || comment.getPhoto().getOwner().getId().equals(user.getId())
                || user.getRole() == Role.MODERATOR;
    }

    public boolean canAccessAlbum(Authentication auth, Long albumId) {
        Utilisateur user = getAuthenticatedUser(auth);
        if (user == null) return false;

        return albumRepository.findById(albumId)
                .map(a -> a.getOwner().getId().equals(user.getId()))
                .orElse(false);
    }

    private Utilisateur getAuthenticatedUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return utilisateurRepository.findByUsername(auth.getName())
                .filter(Utilisateur::isEnabled)
                .orElse(null);
    }

    private boolean isOwner(Photo photo, Utilisateur user) {
        return photo.getOwner().getId().equals(user.getId());
    }
}