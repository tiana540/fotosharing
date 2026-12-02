package local.epul4a.fotosharing.web.mapper;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.service.SecurityService;
import local.epul4a.fotosharing.web.dto.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WebMapper {

    private final SecurityService securityService;

    public WebMapper(SecurityService securityService) {
        this.securityService = securityService;
    }

    public PhotoCardDTO toPhotoCard(Photo p) {
        return new PhotoCardDTO(
                p.getId(),
                p.getTitle(),
                p.getOwner().getUsername(),
                p.getVisibility(),
                p.getCreatedAt(),
                p.getThumbnailFilename() != null
        );
    }

    public PhotoDetailDTO toPhotoDetail(Photo p,
                                        List<Commentaire> commentaires,
                                        List<Partage> partages,
                                        Authentication auth) {
        Long photoId = p.getId();
        boolean canManageShares = securityService.canManageShares(auth, photoId);

        List<CommentDTO> commentDTOs = commentaires.stream()
                .map(c -> new CommentDTO(
                        c.getId(),
                        c.getAuthor().getUsername(),
                        c.getText(),
                        c.getCreatedAt(),
                        securityService.canDeleteComment(auth, c.getId())
                ))
                .toList();

        List<ShareDTO> shareDTOs = canManageShares
                ? partages.stream()
                .map(s -> new ShareDTO(
                        s.getUser().getId(),
                        s.getUser().getUsername(),
                        s.getPermissionLevel(),
                        s.getCreatedAt()
                ))
                .toList()
                : List.of();

        return new PhotoDetailDTO(
                photoId,
                p.getTitle(),
                p.getDescription(),
                p.getOwner().getUsername(),
                p.getVisibility(),
                p.getCreatedAt(),
                p.getContentType(),
                p.getSizeBytes(),
                securityService.canComment(auth, photoId),
                securityService.canEdit(auth, photoId),
                canManageShares,
                securityService.canChangeVisibility(auth, photoId),
                securityService.canDelete(auth, photoId),
                commentDTOs,
                shareDTOs
        );
    }

    public AlbumSummaryDTO toAlbumSummary(Album a, int photoCount) {
        return new AlbumSummaryDTO(
                a.getId(),
                a.getName(),
                a.getDescription(),
                a.getCreatedAt(),
                photoCount
        );
    }

    public AlbumDetailDTO toAlbumDetail(Album a) {
        List<PhotoCardDTO> photos = a.getPhotos().stream()
                .map(this::toPhotoCard)
                .toList();
        return new AlbumDetailDTO(
                a.getId(),
                a.getName(),
                a.getDescription(),
                a.getCreatedAt(),
                photos
        );
    }
}