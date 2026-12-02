package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SharingService {

    private final PartageRepository partageRepository;
    private final PhotoRepository photoRepository;
    private final UtilisateurRepository utilisateurRepository;

    public SharingService(PartageRepository partageRepository,
                          PhotoRepository photoRepository,
                          UtilisateurRepository utilisateurRepository) {
        this.partageRepository = partageRepository;
        this.photoRepository = photoRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @PreAuthorize("@securityService.canManageShares(authentication, #photoId)")
    @Transactional
    public void sharePhoto(Long photoId, String targetUsername, PermissionLevel level) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));
        Utilisateur targetUser = utilisateurRepository.findByUsername(targetUsername.trim())
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur cible introuvable : " + targetUsername));

        if (photo.getOwner().getId().equals(targetUser.getId())) {
            throw new IllegalArgumentException("Vous ne pouvez pas partager une photo avec vous-même.");
        }

        Partage partage = partageRepository.findByPhotoIdAndUserId(photoId, targetUser.getId())
                .orElseGet(() -> {
                    Partage p = new Partage();
                    p.setPhoto(photo);
                    p.setUser(targetUser);
                    return p;
                });

        partage.setPermissionLevel(level);
        partageRepository.save(partage);
    }

    @PreAuthorize("@securityService.canManageShares(authentication, #photoId)")
    @Transactional
    public void revokeShare(Long photoId, Long targetUserId) {
        partageRepository.deleteByPhotoIdAndUserId(photoId, targetUserId);
    }

    @PreAuthorize("@securityService.canManageShares(authentication, #photoId)")
    @Transactional(readOnly = true)
    public List<Partage> listSharesForPhoto(Long photoId) {
        return partageRepository.findByPhotoIdOrderByCreatedAtDesc(photoId);
    }
}