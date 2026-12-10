package tech.selwyn.sysc4806project.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Spring Security setup: which pages are public, our login page, and logout.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Pages anyone can see without logging in. */
    private static final String[] PUBLIC_URLS = {
            "/", "/books", "/books/**",          // home, listing, search, book details
            "/login", "/error",
            "/css/**", "/js/**", "/images/**", "/favicon.ico",
            "/h2-console/**"                     // local dev DB console
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Public pages are open; everything else (cart, checkout, /api/...) needs login
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_URLS).permitAll()
                        .anyRequest().authenticated())

                // Our own login page. The form field is called "email" instead of "username".
                // After login, go back to the page the user was trying to open (or home).
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", false)
                        .failureUrl("/login?error")
                        .permitAll())

                // POST /logout ends the session and goes back home
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/?logout")
                        .permitAll())

                // JS calls to /api/** get a plain 401 when logged out, instead of
                // being redirected to the HTML login page
                .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**")))

                // The H2 console uses frames and its own forms
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    /**
     * Passwords are stored as BCrypt hashes. On login, Spring hashes the typed
     * password and compares it with the stored hash.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
