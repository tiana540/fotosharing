package local.epul4a.fotosharing.web.dto;

import java.time.Instant;

public record AlbumSummaryDTO(
        Long id,
        String name,
        String description,
        Instant createdAt,
        int photoCount
) {}