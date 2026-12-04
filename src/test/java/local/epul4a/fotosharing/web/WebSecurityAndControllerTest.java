package local.epul4a.fotosharing.web;

import local.epul4a.fotosharing.domain.Photo;
import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.repository.AlbumRepository;
import local.epul4a.fotosharing.repository.CommentaireRepository;
import local.epul4a.fotosharing.service.AlbumService;
import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.SecurityService;
import local.epul4a.fotosharing.service.SharingService;
import local.epul4a.fotosharing.service.StorageException;
import local.epul4a.fotosharing.service.UtilisateurService;
import local.epul4a.fotosharing.web.mapper.WebMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@WebMvcTest
@Import({WebMapper.class, WebSecurityAndControllerTest.TestSecurityConfig.class})
class WebSecurityAndControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class TestSecurityConfig {
        @Bean
        SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
            http
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/login", "/register", "/css/**", "/js/**").permitAll()
                            .requestMatchers("/admin/**").hasRole("ADMIN")
                            .anyRequest().authenticated()
                    )
                    .formLogin(form -> form.loginPage("/login").permitAll());
            return http.build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PhotoService photoService;

    @MockitoBean
    private SharingService sharingService;

    @MockitoBean
    private SecurityService securityService;

    @MockitoBean
    private AlbumService albumService;

    @MockitoBean
    private UtilisateurService utilisateurService;

    @MockitoBean
    private CommentaireRepository commentaireRepository;

    @MockitoBean
    private AlbumRepository albumRepository;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void anonymousUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/photos"))
                .andExpect(MockMvcResultMatchers.status().is3xxRedirection())
                .andExpect(MockMvcResultMatchers.redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void authenticatedUserCanAccessPhotosList() throws Exception {
        when(photoService.getUserPhotos(eq("alice"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(MockMvcRequestBuilders.get("/photos"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.view().name("photos/list"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void postWithoutCsrfTokenIsForbidden() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/albums")
                        .param("name", "Vacances"))
                .andExpect(MockMvcResultMatchers.status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void nonAdminCannotAccessAdminUsers() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/admin/users"))
                .andExpect(MockMvcResultMatchers.status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanAccessAdminUsers() throws Exception {
        when(utilisateurService.listUsers(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(MockMvcRequestBuilders.get("/admin/users"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.view().name("admin/users"));
    }

    @Test
    @WithMockUser(username = "modo", roles = "MODERATOR")
    void moderatorSettingPublicPhotoToPrivateRedirectsToPublicTab() throws Exception {
        Utilisateur owner = new Utilisateur();
        owner.setUsername("alice");
        Photo photo = new Photo();
        photo.setOwner(owner);
        when(photoService.getPhotoDetails(10L)).thenReturn(photo);

        mockMvc.perform(MockMvcRequestBuilders.post("/photos/10/visibility")
                        .with(csrf())
                        .param("visibility", Visibility.PRIVATE.name()))
                .andExpect(MockMvcResultMatchers.status().is3xxRedirection())
                .andExpect(MockMvcResultMatchers.redirectedUrl("/photos?tab=public"))
                .andExpect(MockMvcResultMatchers.flash().attributeExists("message"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void uploadStorageErrorRedirectsWithFlashError() throws Exception {
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file", "script.svg", MediaType.IMAGE_JPEG_VALUE, "<svg></svg>".getBytes()
        );
        when(photoService.uploadPhoto(any(), any(), any(), any(), eq("alice")))
                .thenThrow(new StorageException("Format d'image non supporté"));

        mockMvc.perform(MockMvcRequestBuilders.multipart("/photos/upload")
                        .file(invalidFile)
                        .with(csrf())
                        .param("title", "Test SVG")
                        .param("visibility", Visibility.PUBLIC.name()))
                .andExpect(MockMvcResultMatchers.status().is3xxRedirection())
                .andExpect(MockMvcResultMatchers.redirectedUrl("/photos/upload"))
                .andExpect(MockMvcResultMatchers.flash().attributeExists("error"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void addPhotoFromSelectionRedirectsToAlbum() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/albums/add-photo")
                        .with(csrf())
                        .param("albumId", "9")
                        .param("photoId", "1"))
                .andExpect(MockMvcResultMatchers.status().is3xxRedirection())
                .andExpect(MockMvcResultMatchers.redirectedUrl("/albums/9"))
                .andExpect(MockMvcResultMatchers.flash().attributeExists("message"));
    }
}