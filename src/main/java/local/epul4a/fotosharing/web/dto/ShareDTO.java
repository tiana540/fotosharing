package local.epul4a.fotosharing.web.dto;

import local.epul4a.fotosharing.domain.PermissionLevel;
import java.time.Instant;

public record ShareDTO(
        Long userId,
        String username,
        PermissionLevel permissionLevel,
        Instant createdAt
) {}