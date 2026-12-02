package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.Role;
import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.repository.UtilisateurRepository;
import local.epul4a.fotosharing.web.dto.UserRegistrationDTO;
import local.epul4a.fotosharing.web.dto.UserSummaryDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(UtilisateurRepository utilisateurRepository,
                              PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(UserRegistrationDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas.");
        }
        if (utilisateurRepository.existsByUsername(dto.getUsername())) {
            throw new IllegalArgumentException("Ce nom d'utilisateur est déjà utilisé.");
        }
        if (utilisateurRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");
        }

        Utilisateur user = new Utilisateur();
        user.setUsername(dto.getUsername().trim());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole(Role.USER); // Toujours USER à l'inscription
        user.setEnabled(true);
        utilisateurRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Page<UserSummaryDTO> listUsers(Pageable pageable) {
        return utilisateurRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(u -> new UserSummaryDTO(
                        u.getId(), u.getUsername(), u.getEmail(),
                        u.getRole(), u.isEnabled(), u.getCreatedAt()
                ));
    }

    @Transactional
    public void toggleEnabled(Long userId, String currentAdminUsername) {
        Utilisateur target = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));
        if (target.getUsername().equals(currentAdminUsername)) {
            throw new IllegalArgumentException("Vous ne pouvez pas désactiver votre propre compte administrateur.");
        }
        target.setEnabled(!target.isEnabled());
        utilisateurRepository.save(target);
    }
}