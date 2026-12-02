package local.epul4a.fotosharing.security;

import local.epul4a.fotosharing.domain.Role;
import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityAndAuthTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UtilisateurRepository utilisateurRepository;

    @Test
    void adminAccountShouldBeInitializedOnStartup() {
        Utilisateur admin = utilisateurRepository.findByUsername("admin").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.isEnabled()).isTrue();
        assertThat(admin.getPasswordHash()).startsWith("$2a$");
    }

    @Test
    void unauthenticatedUserShouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/photos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void shouldRegisterNewUserWithRoleUserAndAllowLogin() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "claire_test")
                        .param("email", "claire@test.fr")
                        .param("password", "Secret123")
                        .param("confirmPassword", "Secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        Utilisateur created = utilisateurRepository.findByUsername("claire_test").orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.USER);

        mockMvc.perform(formLogin("/login").user("claire_test").password("Secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/photos"));
    }

    @Test
    @WithMockUser(username = "simpleuser", roles = "USER")
    void regularUserShouldBeForbiddenOnAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isForbidden());
    }
}