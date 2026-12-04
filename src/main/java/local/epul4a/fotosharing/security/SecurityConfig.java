package local.epul4a.fotosharing.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/static/**", "/login", "/register").permitAll()
                        // 1. Autoriser uniquement la galerie publique et les détails publics en GET
                        .requestMatchers(HttpMethod.GET, "/photos", "/photos/public/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/photos/{id:[0-9]+}").permitAll() // détail d'une photo (géré dans le controller si publique)
                        .requestMatchers(HttpMethod.GET, "/photos/{id:[0-9]+}/file").permitAll() // fichier binaire

                        // 2. Tout le reste sous /photos (upload, mes photos, etc.) et /albums exige d'être connecté
                        .requestMatchers("/photos/upload", "/albums/**").authenticated()

                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/photos", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );
        return http.build();
    }
}