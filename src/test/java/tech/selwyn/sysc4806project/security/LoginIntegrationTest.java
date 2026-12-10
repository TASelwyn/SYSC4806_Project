package tech.selwyn.sysc4806project.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tech.selwyn.sysc4806project.model.User;
import tech.selwyn.sysc4806project.repository.UserRepository;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the login page (issue #65):
 * seeded users -> AmazinUserDetailsService -> Spring Security form login -> header.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LoginIntegrationTest {

    private static final String ALICE_ID = "e698b2f8-50e1-4e39-9e74-19ac607f75d4";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserDetailsService userDetailsService;

    // ---------- passwords ----------

    @Test
    void seededPasswordsAreStoredAsBcryptHashes() {
        User alice = userRepository.findByEmailIgnoreCase("alice@amazin.com").orElseThrow();

        assertNotEquals("password123", alice.getPassword());
        assertTrue(alice.getPassword().startsWith("$2a$"));
        assertTrue(passwordEncoder.matches("password123", alice.getPassword()));
    }

    @Test
    void userDetailsHaveOurIdFirstNameAndRole() {
        AmazinUserDetails details =
                (AmazinUserDetails) userDetailsService.loadUserByUsername("ALICE@amazin.com");

        assertEquals(ALICE_ID, details.getId().toString());
        assertEquals("Alice", details.getFirstName());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
    }

    // ---------- logging in and out ----------

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("name=\"email\"")))
                .andExpect(content().string(containsString("name=\"password\"")));
    }

    @Test
    void correctEmailAndPasswordLogsIn() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email")
                        .user("alice@amazin.com").password("password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("alice@amazin.com"));
    }

    @Test
    void wrongPasswordShowsError() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email")
                        .user("alice@amazin.com").password("wrong"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());

        mockMvc.perform(get("/login").param("error", ""))
                .andExpect(content().string(containsString("Wrong email or password")));
    }

    @Test
    void unknownEmailShowsError() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email")
                        .user("nobody@amazin.com").password("password123"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void logoutEndsSessionAndGoesHome() throws Exception {
        mockMvc.perform(post("/logout").with(user(aliceDetails())).with(csrf()))
                .andExpect(redirectedUrl("/?logout"))
                .andExpect(unauthenticated());
    }

    // ---------- what guests can and can't open ----------

    @Test
    void guestsCanBrowseBooks() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/books")).andExpect(status().isOk());
    }

    @Test
    void guestOpeningCartIsSentToLogin() throws Exception {
        // a browser asks for HTML, so it gets the login page (not a 401)
        mockMvc.perform(get("/cart/" + ALICE_ID).accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void guestCallingApiGets401() throws Exception {
        mockMvc.perform(get("/api/cart/" + ALICE_ID)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void changingDataWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/checkout/" + ALICE_ID).with(user(aliceDetails())))
                .andExpect(status().isForbidden());
    }

    // ---------- header ----------

    @Test
    void headerShowsLoginLinkForGuests() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(content().string(containsString("Log in")))
                .andExpect(content().string(not(containsString("Log out"))));
    }

    @Test
    void headerGreetsLoggedInUserAndExposesTheirId() throws Exception {
        mockMvc.perform(get("/").with(user(aliceDetails())))
                .andExpect(content().string(containsString("Alice")))
                .andExpect(content().string(containsString("Log out")))
                .andExpect(content().string(containsString(
                        "<meta name=\"amazin-user-id\" content=\"" + ALICE_ID + "\"")));
    }

    private UserDetails aliceDetails() {
        return userDetailsService.loadUserByUsername("alice@amazin.com");
    }
}
