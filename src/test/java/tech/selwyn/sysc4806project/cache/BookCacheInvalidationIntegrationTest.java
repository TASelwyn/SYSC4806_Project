package tech.selwyn.sysc4806project.cache;

import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.repository.BookRepository;
import tech.selwyn.sysc4806project.repository.CartRepository;
import tech.selwyn.sysc4806project.repository.OrderRepository;
import tech.selwyn.sysc4806project.service.CatalogService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that cached books are evicted when their stock changes.
 * Runs without the redis profile, so the cache manager only has the Caffeine layer.
 * BookCacheInvalidator goes through the same cache manager either way.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser // cart/checkout/user APIs need a logged-in user
class BookCacheInvalidationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private BookCacheInvalidator invalidator;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private PlatformTransactionManager txManager;

    @Autowired
    private BookRepository bookRepo;

    @Autowired
    private CartRepository cartRepo;

    @Autowired
    private OrderRepository orderRepo;

    private final UUID alice = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private Book hobbit;
    private Cache details;
    private Cache catalogue;

    @BeforeEach
    void setUp() {
        details = cacheManager.getCache(CacheNames.BOOK_DETAILS);
        catalogue = cacheManager.getCache(CacheNames.BOOKS);
        cleanUp();
        hobbit = bookRepo.save(Book.builder()
                .isbn("9780261103573").title("The Hobbit").author("Test Author").publisher("Test Publisher")
                .description("A test book").price(new BigDecimal("15.99")).stockQuantity(3)
                .build());
    }

    @AfterEach
    void tearDown() {
        cleanUp();
    }

    private void cleanUp() {
        orderRepo.deleteAll();
        cartRepo.deleteAll();
        bookRepo.deleteAll();
        details.clear();
        catalogue.clear();
    }

    private void fillBothCaches() {
        catalogService.getBookById(hobbit.getId());
        catalogService.getAllBooks();
        assertNotNull(details.get(hobbit.getId()), "book should be cached");
        assertNotNull(catalogue.get(SimpleKey.EMPTY), "catalogue should be cached");
    }

    private boolean catalogueCached() {
        return catalogue.get(SimpleKey.EMPTY) != null;
    }

    @Test
    void checkoutEvictsTheBookAndTheCatalogueSoTheNewStockIsShown() throws Exception {
        fillBothCaches();

        mockMvc.perform(patch("/api/cart/" + alice).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"bookId\": \"" + hobbit.getId() + "\", \"quantity\": 2 }"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/checkout/" + alice).with(csrf()))
                .andExpect(status().isCreated());

        assertNull(details.get(hobbit.getId()), "checkout must evict the book");
        assertFalse(catalogueCached(), "checkout must clear the catalogue");
        assertEquals(1, catalogService.getBookById(hobbit.getId()).orElseThrow().getStockQuantity());
        List<Book> all = catalogService.getAllBooks();
        assertEquals(1, all.getFirst().getStockQuantity());
    }

    @Test
    void failedCheckoutKeepsTheCache() throws Exception {
        fillBothCaches();

        mockMvc.perform(patch("/api/cart/" + alice).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"bookId\": \"" + hobbit.getId() + "\", \"quantity\": 3 }"))
                .andExpect(status().isOk());
        hobbit.setStockQuantity(1);
        bookRepo.save(hobbit);
        details.clear();
        catalogue.clear();
        fillBothCaches();

        mockMvc.perform(post("/api/checkout/" + alice).with(csrf()))
                .andExpect(status().isConflict());

        assertNotNull(details.get(hobbit.getId()), "stock didn't change, so keep the entry");
        assertTrue(catalogueCached(), "stock didn't change, so keep the catalogue");
    }

    @Test
    void evictionWaitsUntilTheTransactionCommits() {
        fillBothCaches();

        new TransactionTemplate(txManager).executeWithoutResult(tx -> {
            invalidator.evictBook(hobbit.getId());
            assertNotNull(details.get(hobbit.getId()), "must not evict before commit");
            assertTrue(catalogueCached(), "must not clear before commit");
        });

        assertNull(details.get(hobbit.getId()), "must evict after commit");
        assertFalse(catalogueCached(), "must clear after commit");
    }

    @Test
    void staleStockCachedDuringCheckoutIsRemovedAfterCommit() {
        fillBothCaches();
        Book staleCopy = hobbit; // still says stock = 3

        new TransactionTemplate(txManager).executeWithoutResult(tx -> {
            // BookRepository's @CacheEvict runs right away, before the commit
            bookRepo.decrementStock(hobbit.getId(), 2);
            assertNull(details.get(hobbit.getId()), "@CacheEvict on decrementStock evicts immediately");
            invalidator.evictBook(hobbit.getId()); // same order as CheckoutService

            // Before the commit, another request reads the old committed stock and caches it again
            details.put(hobbit.getId(), staleCopy);
            catalogue.put(SimpleKey.EMPTY, List.of(staleCopy));
        });

        assertNull(details.get(hobbit.getId()), "the stale copy must be gone after commit");
        assertFalse(catalogueCached(), "the stale catalogue must be gone after commit");
        assertEquals(1, catalogService.getBookById(hobbit.getId()).orElseThrow().getStockQuantity());
    }

    @Test
    void rolledBackTransactionDoesNotEvict() {
        fillBothCaches();

        new TransactionTemplate(txManager).executeWithoutResult(tx -> {
            invalidator.evictBook(hobbit.getId());
            tx.setRollbackOnly();
        });

        assertNotNull(details.get(hobbit.getId()), "nothing changed in the database, so keep the entry");
        assertTrue(catalogueCached());
    }

    @Test
    void evictionOutsideATransactionHappensRightAway() {
        fillBothCaches();

        invalidator.evictBook(hobbit.getId());

        assertNull(details.get(hobbit.getId()));
        assertFalse(catalogueCached());
    }
}
