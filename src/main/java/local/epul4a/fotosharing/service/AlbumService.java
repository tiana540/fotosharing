package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlbumService {

    private final AlbumRepository albumRepository;
    private final PhotoRepository photoRepository;
    private final UtilisateurRepository utilisateurRepository;

    public AlbumService(AlbumRepository albumRepository,
                        PhotoRepository photoRepository,
                        UtilisateurRepository utilisateurRepository) {
        this.albumRepository = albumRepository;
        this.photoRepository = photoRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional
    public Album createAlbum(String name, String description, String username) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'album est obligatoire.");
        }
        Utilisateur owner = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));

        Album album = new Album();
        album.setName(name.trim());
        album.setDescription(description != null ? description.trim() : null);
        album.setOwner(owner);
        return albumRepository.save(album);
    }

    @Transactional(readOnly = true)
    public Page<Album> getUserAlbums(String username, Pageable pageable) {
        Utilisateur owner = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
        return albumRepository.findByOwnerIdOrderByCreatedAtDesc(owner.getId(), pageable);
    }

    @PreAuthorize("@securityService.canAccessAlbum(authentication, #albumId)")
    @Transactional(readOnly = true)
    public Album getAlbumDetails(Long albumId) {
        return albumRepository.findWithPhotosById(albumId)
                .orElseThrow(() -> new ResourceNotFoundException("Album introuvable."));
    }

    @PreAuthorize("@securityService.canAccessAlbum(authentication, #albumId) and @securityService.canViewPhoto(authentication, #photoId)")
    @Transactional
    public void addPhotoToAlbum(Long albumId, Long photoId) {
        Album album = albumRepository.findWithPhotosById(albumId)
                .orElseThrow(() -> new ResourceNotFoundException("Album introuvable."));
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));
        album.getPhotos().add(photo);
        albumRepository.save(album);
    }

    @PreAuthorize("@securityService.canAccessAlbum(authentication, #albumId)")
    @Transactional
    public void removePhotoFromAlbum(Long albumId, Long photoId) {
        Album album = albumRepository.findWithPhotosById(albumId)
                .orElseThrow(() -> new ResourceNotFoundException("Album introuvable."));
        album.getPhotos().removeIf(p -> p.getId().equals(photoId));
        albumRepository.save(album);
    }

    @PreAuthorize("@securityService.canAccessAlbum(authentication, #albumId)")
    @Transactional
    public void deleteAlbum(Long albumId) {
        albumRepository.deleteById(albumId);
    }
}