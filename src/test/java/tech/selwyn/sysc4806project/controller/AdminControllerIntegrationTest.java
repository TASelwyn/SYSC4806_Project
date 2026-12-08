package tech.selwyn.sysc4806project.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.repository.BookRepository;
import tech.selwyn.sysc4806project.repository.CartRepository;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the admin books API: only admins get in, and creating,
 * editing and deleting a book reaches the database and the cached catalogue.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerIntegrationTest {

    private static final String ISBN = "9990000000001";
    private static final String OTHER_ISBN = "9990000000002";
    private static final UUID CART_USER = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository bookRepo;

    @Autowired
    private CartRepository cartRepo;

    @AfterEach
    void tearDown() {
        cartRepo.deleteById(CART_USER);
        bookRepo.findAll().stream()
                .filter(b -> b.getIsbn().equals(ISBN) || b.getIsbn().equals(OTHER_ISBN))
                .forEach(bookRepo::delete);
    }

    private Book saveBook(String isbn) {
        return bookRepo.save(Book.builder().isbn(isbn).title("Admin Test Book").author("Tester")
                .price(new BigDecimal("12.50")).stockQuantity(4).build());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String isbn, String title) {
        return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                { "isbn": "%s", "title": "%s", "author": "Tester", "publisher": "Pub",
                  "price": 12.50, "stockQuantity": 4 }
                """.formatted(isbn, title));
    }

    // ---------- access ----------

    @Test
    void guestGets401() throws Exception {
        mockMvc.perform(json(post("/api/admin/books"), ISBN, "Sneaky")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void normalUserIsForbidden() throws Exception {
        Book book = saveBook(ISBN);
        mockMvc.perform(json(post("/api/admin/books"), OTHER_ISBN, "Sneaky")).andExpect(status().isForbidden());
        mockMvc.perform(json(patch("/api/admin/books/" + book.getId()), ISBN, "Sneaky")).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/books/" + book.getId()).with(csrf())).andExpect(status().isForbidden());

        assertTrue(bookRepo.findByIsbnContainingIgnoreCase(OTHER_ISBN).isEmpty());
        assertEquals("Admin Test Book", bookRepo.findById(book.getId()).orElseThrow().getTitle());
    }

    /** Logs in through the real login form and returns the session the browser would keep. */
    private MockHttpSession logIn(String email) throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin("/login").userParameter("email")
                        .user(email).password("password123"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getRequest().getSession(false);
    }

    @Test
    void realLoginSessionLetsAdminInButNotNormalUser() throws Exception {
        mockMvc.perform(json(post("/api/admin/books"), ISBN, "Session Book").session(logIn("alice@amazin.com")))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(post("/api/admin/books"), ISBN, "Session Book").session(logIn("admin@amazin.com")))
                .andExpect(status().isCreated());
    }

    // ---------- create / update / delete ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesBookAndItShowsInCatalogue() throws Exception {
        mockMvc.perform(get("/books")); // fill the catalogue cache first

        mockMvc.perform(json(post("/api/admin/books"), ISBN, "Brand New Book"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.title").value("Brand New Book"));

        Book saved = bookRepo.findByIsbnContainingIgnoreCase(ISBN).getFirst();
        assertEquals(0, new BigDecimal("12.50").compareTo(saved.getPrice()));
        mockMvc.perform(get("/books")).andExpect(content().string(containsString("Brand New Book")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidBookIs400() throws Exception {
        mockMvc.perform(json(post("/api/admin/books"), "", "  ")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/admin/books").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"isbn\": \"" + ISBN + "\", \"title\": \"T\", \"author\": \"A\", \"price\": -1 }"))
                .andExpect(status().isBadRequest());
        assertTrue(bookRepo.findByIsbnContainingIgnoreCase(ISBN).isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void duplicateIsbnIs409() throws Exception {
        saveBook(ISBN);
        mockMvc.perform(json(post("/api/admin/books"), ISBN, "Copycat")).andExpect(status().isConflict());
        assertEquals(1, bookRepo.findByIsbnContainingIgnoreCase(ISBN).size());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminEditsBookAndDetailPageShowsChange() throws Exception {
        Book book = saveBook(ISBN);
        mockMvc.perform(get("/books/" + book.getId())); // cache the detail page

        mockMvc.perform(json(patch("/api/admin/books/" + book.getId()), ISBN, "Renamed Book"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed Book"));

        assertEquals("Renamed Book", bookRepo.findById(book.getId()).orElseThrow().getTitle());
        mockMvc.perform(get("/books/" + book.getId())).andExpect(content().string(containsString("Renamed Book")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void editChangesOnlyTheGivenFields() throws Exception {
        Book book = saveBook(ISBN);
        mockMvc.perform(patch("/api/admin/books/" + book.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"price\": 20.00, \"id\": \"" + UUID.randomUUID() + "\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(book.getId().toString()));

        Book saved = bookRepo.findById(book.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("20.00").compareTo(saved.getPrice()));
        assertEquals("Admin Test Book", saved.getTitle());
        assertEquals(4, saved.getStockQuantity());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidEditIs400AndChangesNothing() throws Exception {
        Book book = saveBook(ISBN);
        for (String body : new String[]{"{ \"title\": \"\" }", "{ \"price\": -1 }", "{ \"title\": \"" + "x".repeat(256) + "\" }", "{ \"price\": 1.999 }", "{ \"stockQuantity\": \"lots\" }"}) {
            mockMvc.perform(patch("/api/admin/books/" + book.getId()).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertEquals("Admin Test Book", bookRepo.findById(book.getId()).orElseThrow().getTitle());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void editingUnknownBookIs404() throws Exception {
        mockMvc.perform(json(patch("/api/admin/books/" + UUID.randomUUID()), ISBN, "Ghost"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminDeletesBook() throws Exception {
        Book book = saveBook(ISBN);
        mockMvc.perform(delete("/api/admin/books/" + book.getId()).with(csrf()))
                .andExpect(status().isNoContent());
        assertTrue(bookRepo.findById(book.getId()).isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void bookInACartIs409OnDelete() throws Exception {
        Book book = saveBook(OTHER_ISBN);
        mockMvc.perform(patch("/api/cart/" + CART_USER).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"bookId\": \"" + book.getId() + "\", \"quantity\": 1 }"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/admin/books/" + book.getId()).with(csrf()))
                .andExpect(status().isConflict());
        assertTrue(bookRepo.findById(book.getId()).isPresent());
    }
}
