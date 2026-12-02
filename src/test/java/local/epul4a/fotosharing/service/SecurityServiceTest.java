package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityServiceTest {

    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private PhotoRepository photoRepository;
    @Mock private PartageRepository partageRepository;
    @Mock private CommentaireRepository commentaireRepository;
    @Mock private AlbumRepository albumRepository;

    @InjectMocks private SecurityService securityService;

    private Utilisateur alice;
    private Utilisateur bob;
    private Photo privatePhoto;
    private Photo publicPhoto;
    private Authentication authAlice;
    private Authentication authBob;

    @BeforeEach
    void setUp() {
        alice = new Utilisateur();
        alice.setId(1L);
        alice.setUsername("alice");
        alice.setEnabled(true);
        alice.setRole(Role.USER);

        bob = new Utilisateur();
        bob.setId(2L);
        bob.setUsername("bob");
        bob.setEnabled(true);
        bob.setRole(Role.USER);

        privatePhoto = new Photo();
        privatePhoto.setId(10L);
        privatePhoto.setOwner(alice);
        privatePhoto.setVisibility(Visibility.PRIVATE);

        publicPhoto = new Photo();
        publicPhoto.setId(20L);
        publicPhoto.setOwner(alice);
        publicPhoto.setVisibility(Visibility.PUBLIC);

        authAlice = new UsernamePasswordAuthenticationToken("alice", "pass", java.util.List.of());
        authBob = new UsernamePasswordAuthenticationToken("bob", "pass", java.util.List.of());
    }

    @Test
    void ownerCanDoEverythingOnPrivatePhoto() {
        when(utilisateurRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));

        assertThat(securityService.canViewPhoto(authAlice, 10L)).isTrue();
        assertThat(securityService.canComment(authAlice, 10L)).isTrue();
        assertThat(securityService.canEdit(authAlice, 10L)).isTrue();
        assertThat(securityService.canManageShares(authAlice, 10L)).isTrue();
        assertThat(securityService.canDelete(authAlice, 10L)).isTrue();
    }

    @Test
    void strangerCannotViewPrivatePhoto() {
        when(utilisateurRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        assertThat(securityService.canViewPhoto(authBob, 10L)).isFalse();
    }

    @Test
    void sharedReadAllowsViewOnlyNotComment() {
        Partage share = new Partage();
        share.setPermissionLevel(PermissionLevel.READ);

        when(utilisateurRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.of(share));

        assertThat(securityService.canViewPhoto(authBob, 10L)).isTrue();
        assertThat(securityService.canComment(authBob, 10L)).isFalse();
        assertThat(securityService.canEdit(authBob, 10L)).isFalse();
    }

    @Test
    void sharedCommentAllowsComment() {
        Partage share = new Partage();
        share.setPermissionLevel(PermissionLevel.COMMENT);

        when(utilisateurRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.of(share));

        assertThat(securityService.canComment(authBob, 10L)).isTrue();
        assertThat(securityService.canEdit(authBob, 10L)).isFalse();
    }

    @Test
    void sharedAdminAllowsEditAndShareButNotDelete() {
        Partage share = new Partage();
        share.setPermissionLevel(PermissionLevel.ADMIN);

        when(utilisateurRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(photoRepository.findById(10L)).thenReturn(Optional.of(privatePhoto));
        when(partageRepository.findByPhotoIdAndUserId(10L, 2L)).thenReturn(Optional.of(share));

        assertThat(securityService.canEdit(authBob, 10L)).isTrue();
        assertThat(securityService.canManageShares(authBob, 10L)).isTrue();
        assertThat(securityService.canDelete(authBob, 10L)).isFalse();
    }

    @Test
    void anyAuthenticatedUserCanViewPublicPhoto() {
        when(utilisateurRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(photoRepository.findById(20L)).thenReturn(Optional.of(publicPhoto));

        assertThat(securityService.canViewPhoto(authBob, 20L)).isTrue();
        assertThat(securityService.canComment(authBob, 20L)).isFalse();
    }

    @Test
    void disabledUserIsDeniedEverywhere() {
        bob.setEnabled(false);
        when(utilisateurRepository.findByUsername("bob")).thenReturn(Optional.of(bob));

        assertThat(securityService.canViewPhoto(authBob, 20L)).isFalse();
    }
}