package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class LoginAttemptService {

    public static final int MAX_FAILED_ATTEMPTS = 3;
    private static final long LOCK_TIME_DURATION_MINUTES = 3;

    private final UtilisateurRepository utilisateurRepository;

    public LoginAttemptService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    @Transactional
    public void loginFailed(String username) {
        utilisateurRepository.findByUsername(username).ifPresent(user -> {
            if (user.isEnabled() && user.getLockTime() == null) {
                int newFailAttempts = user.getFailedAttempt() + 1;
                user.setFailedAttempt(newFailAttempts);

                if (newFailAttempts >= MAX_FAILED_ATTEMPTS) {
                    user.setLockTime(LocalDateTime.now());
                }
                utilisateurRepository.save(user);
            }
        });
    }

    @Transactional
    public void loginSucceeded(String username) {
        utilisateurRepository.findByUsername(username).ifPresent(user -> {
            if (user.getFailedAttempt() > 0 || user.getLockTime() != null) {
                user.setFailedAttempt(0);
                user.setLockTime(null);
                utilisateurRepository.save(user);
            }
        });
    }

    @Transactional
    public boolean isAccountLocked(Utilisateur user) {
        if (user.getLockTime() == null) {
            return false;
        }

        // Vérifie si la durée de blocage (3 min) est écoulée
        if (user.getLockTime().plusMinutes(LOCK_TIME_DURATION_MINUTES).isBefore(LocalDateTime.now())) {
            user.setLockTime(null);
            user.setFailedAttempt(0);
            utilisateurRepository.save(user);
            return false;
        }

        return true;
    }
}