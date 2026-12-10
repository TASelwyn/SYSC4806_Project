package tech.selwyn.sysc4806project.controller;

import org.springframework.context.annotation.Import;
import tech.selwyn.sysc4806project.security.SecurityConfig;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.service.RecommendationService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecommendationController.class)
@Import(SecurityConfig.class) // use our real security rules
@WithMockUser // these endpoints need a logged-in user
class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecommendationService recommendationService;

    private final UUID alice = UUID.fromString("e698b2f8-50e1-4e39-9e74-19ac607f75d4");

    private final Book hobbit = Book.builder()
            .id(UUID.fromString("33333333-3333-4333-8333-333333333333"))
            .isbn("9780000000000")
            .title("The Hobbit")
            .author("J.R.R. Tolkien")
            .price(new BigDecimal("15.99"))
            .imageUrl("/img/hobbit.jpg")
            .stockQuantity(5)
            .build();

    @Test
    void returnsRecommendedBooksAsJson() throws Exception {
        when(recommendationService.recommendFor(alice, RecommendationService.DEFAULT_LIMIT))
                .thenReturn(List.of(hobbit));

        mockMvc.perform(get("/api/users/{id}/recommendations", alice))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(hobbit.getId().toString()))
                .andExpect(jsonPath("$[0].title").value("The Hobbit"))
                .andExpect(jsonPath("$[0].author").value("J.R.R. Tolkien"))
                .andExpect(jsonPath("$[0].price").value(15.99))
                .andExpect(jsonPath("$[0].imageUrl").value("/img/hobbit.jpg"))
                // BookDto only: stock and ISBN are not exposed
                .andExpect(jsonPath("$[0].stockQuantity").doesNotExist())
                .andExpect(jsonPath("$[0].isbn").doesNotExist());
    }

    @Test
    void passesLimitToService() throws Exception {
        when(recommendationService.recommendFor(alice, 3)).thenReturn(List.of());

        mockMvc.perform(get("/api/users/{id}/recommendations", alice).param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(recommendationService).recommendFor(alice, 3);
    }

    @Test
    void limitOutOfRangeIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/users/{id}/recommendations", alice).param("limit", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/users/{id}/recommendations", alice).param("limit", "21"))
                .andExpect(status().isBadRequest());

        verify(recommendationService, never()).recommendFor(any(), anyInt());
    }

    @Test
    void unknownUserIsNotFound() throws Exception {
        when(recommendationService.recommendFor(eq(alice), anyInt()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        mockMvc.perform(get("/api/users/{id}/recommendations", alice))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidUuidIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/users/not-a-uuid/recommendations"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithAnonymousUser
    void loggedOutUserGets401() throws Exception {
        mockMvc.perform(get("/api/users/{id}/recommendations", alice))
                .andExpect(status().isUnauthorized());

        verify(recommendationService, never()).recommendFor(any(), anyInt());
    }
}
