package tech.selwyn.sysc4806project.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks when the "Suggested for you" section is part of the home page.
 * The books inside it are loaded in the browser by js/recommendations.js.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RecommendationUiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserDetailsService userDetailsService;

    @Test
    void loggedInUserGetsSuggestedBooksSectionAndScript() throws Exception {
        UserDetails alice = userDetailsService.loadUserByUsername("alice@amazin.com");

        mockMvc.perform(get("/").with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"recommendations\"")))
                .andExpect(content().string(containsString("Suggested for you")))
                .andExpect(content().string(containsString("/js/recommendations.js")));
    }

    @Test
    void guestDoesNotGetSuggestedBooksSection() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"recommendations\""))))
                .andExpect(content().string(not(containsString("/js/recommendations.js"))));
    }

    @Test
    void scriptIsServed() throws Exception {
        mockMvc.perform(get("/js/recommendations.js"))
                .andExpect(status().isOk());
    }
}
