package local.epul4a.fotosharing.web.dto;

import java.time.Instant;

public record CommentDTO(
        Long id,
        String authorUsername,
        String text,
        Instant createdAt,
        boolean canDelete
) {}