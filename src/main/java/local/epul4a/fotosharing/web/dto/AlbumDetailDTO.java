package local.epul4a.fotosharing.web.dto;

import java.time.Instant;
import java.util.List;

public record AlbumDetailDTO(
        Long id,
        String name,
        String description,
        Instant createdAt,
        List<PhotoCardDTO> photos
) {}