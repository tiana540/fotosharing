package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private PhotoRepository photoRepository;
    @Mock
    private PartageRepository partageRepository;
    @Mock
    private CommentaireRepository commentaireRepository;
    @Mock
    private AlbumRepository albumRepository;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private SecurityService securityService;

    private Utilisateur owner;
    private Utilisateur otherUser;
    private Utilisateur disabledUser;
    private Photo privatePhoto;
    private Photo publicPhoto;

    @BeforeEach
    void setUp() {
        owner = new Utilisateur();
        owner.setId(1L);
        owner.setUsername("owner");
        owner.setEnabled(true);

        otherUser = new Utilisateur();
        otherUser.setId(2L);
        otherUser.setUsername("userA");
        otherUser.setEnabled(true);

        disabledUser = new Utilisateur();
        disabledUser.setId(3L);
        disabledUser.setUsername("disabled");
        disabledUser.setEnabled(false);

        privatePhoto = new Photo();
        privatePhoto.setId(10L);
        privatePhoto.setVisibility(Visibility.PRIVATE);
        privatePhoto.setOwner(owner);

        publicPhoto = new Photo();
        publicPhoto.setId(20L);
        publicPhoto.setVisibility(Visibility.PUBLIC);
        publicPhoto.setOwner(owner);
    }

    @Test
    void proprietaireConsulteSaPhotoPrivee_autorise() {
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("owner");
        when(utilisateurRepository.findByUsername("owner")).thenReturn(Optional.of(owner));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));

        boolean result = securityService.canViewPhoto(authentication, 10L);
        assertThat(result).isTrue();
    }

    @Test
    void utilisateurAConsultePhotoPriveeDeB_refuse() {
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("userA");
        when(utilisateurRepository.findByUsername("userA")).thenReturn(Optional.of(otherUser));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        boolean result = securityService.canViewPhoto(authentication, 10L);
        assertThat(result).isFalse();
    }

    @Test
    void aConsultePhotoPartageeEnRead_autorise() {
        Partage partage = new Partage();
        partage.setPermissionLevel(PermissionLevel.READ);

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("userA");
        when(utilisateurRepository.findByUsername("userA")).thenReturn(Optional.of(otherUser));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.of(partage));

        boolean result = securityService.canViewPhoto(authentication, 10L);
        assertThat(result).isTrue();
    }

    @Test
    void aCommentePhotoEnRead_refuse() {
        Partage partage = new Partage();
        partage.setPermissionLevel(PermissionLevel.READ);

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("userA");
        when(utilisateurRepository.findByUsername("userA")).thenReturn(Optional.of(otherUser));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.of(partage));

        boolean result = securityService.canComment(authentication, 10L);
        assertThat(result).isFalse();
    }

    @Test
    void aCommenteApresPassageEnComment_autorise() {
        Partage partage = new Partage();
        partage.setPermissionLevel(PermissionLevel.COMMENT);

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("userA");
        when(utilisateurRepository.findByUsername("userA")).thenReturn(Optional.of(otherUser));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.of(partage));

        boolean result = securityService.canComment(authentication, 10L);
        assertThat(result).isTrue();
    }

    @Test
    void aConsultePhotoPublicDeB_autorise() {
        when(photoRepository.findById(20L)).thenReturn(Optional.of(publicPhoto));

        // Fonctionne même en mode anonyme (auth = null)
        boolean result = securityService.canViewPhoto(null, 20L);
        assertThat(result).isTrue();
    }

    @Test
    void aSupprimePhotoEnPartageAdmin_refuse() {
        Partage partage = new Partage();
        partage.setPermissionLevel(PermissionLevel.ADMIN);

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("userA");
        when(utilisateurRepository.findByUsername("userA")).thenReturn(Optional.of(otherUser));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));

        // Seul le propriétaire peut supprimer une photo selon canDelete
        boolean result = securityService.canDelete(authentication, 10L);
        assertThat(result).isFalse();
    }

    @Test
    void utilisateurDesactive_refuse() {
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("disabled");
        when(utilisateurRepository.findByUsername("disabled")).thenReturn(Optional.of(disabledUser));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));

        boolean result = securityService.canViewPhoto(authentication, 10L);
        assertThat(result).isFalse();
    }
}