package local.epul4a.fotosharing.web.dto;

import local.epul4a.fotosharing.domain.Visibility;
import java.time.Instant;

public record PhotoCardDTO(
        Long id,
        String title,
        String ownerUsername,
        Visibility visibility,
        Instant createdAt,
        boolean hasThumbnail
) {}