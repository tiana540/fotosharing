package local.epul4a.fotosharing.web.dto;

import local.epul4a.fotosharing.domain.Visibility;
import java.time.Instant;
import java.util.List;

public record PhotoDetailDTO(
        Long id,
        String title,
        String description,
        String ownerUsername,
        Visibility visibility,
        Instant createdAt,
        String contentType,
        long sizeBytes,
        boolean canComment,
        boolean canEdit,
        boolean canManageShares,
        boolean canChangeVisibility,
        boolean canDelete,
        List<CommentDTO> comments,
        List<ShareDTO> shares
) {}