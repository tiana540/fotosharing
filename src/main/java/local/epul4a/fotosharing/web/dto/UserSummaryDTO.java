package local.epul4a.fotosharing.web.dto;

import local.epul4a.fotosharing.domain.Role;
import java.time.Instant;

public record UserSummaryDTO(
        Long id,
        String username,
        String email,
        Role role,
        boolean enabled,
        Instant createdAt
) {}