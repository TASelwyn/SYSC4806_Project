package tech.selwyn.sysc4806project.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.repository.BookRepository;
import tech.selwyn.sysc4806project.repository.OrderRepository;
import tech.selwyn.sysc4806project.repository.UserBookPurchase;
import tech.selwyn.sysc4806project.repository.UserRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RecommendationService.
 * Repositories are Mockito mocks, so no database is needed.
 */
@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private OrderRepository orderRepo;

    @Mock
    private UserRepository userRepo;

    @Mock
    private BookRepository bookRepo;

    @InjectMocks
    private RecommendationService recommendationService;

    private final UUID alice = UUID.fromString("e698b2f8-50e1-4e39-9e74-19ac607f75d4");
    private final UUID bob = UUID.fromString("e80a357d-300c-4d3d-a895-18498fabc5a6");
    private final UUID carol = UUID.fromString("67e5ef06-440c-4981-be34-6d2b431fe245");
    private final UUID dave = UUID.fromString("0c4b8f1e-6a2d-4f7b-9e3a-5d1c2b7a8f90");

    private final Book dune = book("11111111-1111-4111-8111-111111111111", "Dune");
    private final Book emma = book("22222222-2222-4222-8222-222222222222", "Emma");
    private final Book hobbit = book("33333333-3333-4333-8333-333333333333", "The Hobbit");
    private final Book ulysses = book("44444444-4444-4444-8444-444444444444", "Ulysses");
    private final Book orwell = book("55555555-5555-4555-8555-555555555555", "1984");

    private static Book book(String id, String title) {
        return Book.builder()
                .id(UUID.fromString(id))
                .isbn("9780000000000")
                .title(title)
                .author("Test Author")
                .price(new BigDecimal("10.00"))
                .stockQuantity(5)
                .build();
    }

    /** Builds purchase rows: user, book, book, ... */
    private static List<UserBookPurchase> bought(UUID user, Book... books) {
        List<UserBookPurchase> rows = new ArrayList<>();
        for (Book b : books) {
            rows.add(new UserBookPurchase(user, b.getId()));
        }
        return rows;
    }

    @SafeVarargs
    private void givenPurchases(List<UserBookPurchase>... perUser) {
        List<UserBookPurchase> all = new ArrayList<>();
        for (List<UserBookPurchase> rows : perUser) {
            all.addAll(rows);
        }
        when(orderRepo.findAllUserBookPurchases()).thenReturn(all);
    }

    /** bookRepo.findAllById returns the matching books from our test catalog, in any order. */
    private void givenCatalog() {
        Map<UUID, Book> catalog = List.of(dune, emma, hobbit, ulysses, orwell).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));
        when(bookRepo.findAllById(anyIterable())).thenAnswer(inv -> {
            Iterable<UUID> ids = inv.getArgument(0);
            List<Book> found = new ArrayList<>();
            ids.forEach(id -> found.add(catalog.get(id)));
            // reverse to prove the service restores ranked order itself
            Collections.reverse(found);
            return found;
        });
    }

    // ---------- jaccard ----------

    @Test
    void jaccardIsSharedOverUnion() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        // {a, b} vs {a, c}: 1 shared out of 3 distinct
        assertEquals(1.0 / 3, RecommendationService.jaccard(Set.of(a, b), Set.of(a, c)), 1e-9);
    }

    @Test
    void jaccardOfIdenticalSetsIsOne() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertEquals(1.0, RecommendationService.jaccard(Set.of(a, b), Set.of(a, b)), 1e-9);
    }

    @Test
    void jaccardOfDisjointOrEmptySetsIsZero() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertEquals(0.0, RecommendationService.jaccard(Set.of(a), Set.of(b)), 1e-9);
        assertEquals(0.0, RecommendationService.jaccard(Set.of(), Set.of(b)), 1e-9);
    }

    // ---------- recommendFor ----------

    @Test
    void unknownUserThrows404() {
        when(userRepo.existsById(alice)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> recommendationService.recommendFor(alice, 5));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(orderRepo, bookRepo);
    }

    @Test
    void userWithNoOrdersGetsEmptyList() {
        when(userRepo.existsById(alice)).thenReturn(true);
        givenPurchases(bought(bob, dune, emma));

        assertTrue(recommendationService.recommendFor(alice, 5).isEmpty());
        verifyNoInteractions(bookRepo);
    }

    @Test
    void recommendsWhatSimilarUserBoughtButNotWhatUserAlreadyHas() {
        when(userRepo.existsById(alice)).thenReturn(true);
        givenCatalog();
        // Alice {Dune, Emma}, Bob {Dune, Hobbit} -> Alice should get Hobbit only
        givenPurchases(bought(alice, dune, emma), bought(bob, dune, hobbit));

        List<Book> result = recommendationService.recommendFor(alice, 5);

        assertEquals(List.of(hobbit), result);
    }

    @Test
    void ranksBooksFromMoreSimilarUsersHigherAndIgnoresDissimilarUsers() {
        when(userRepo.existsById(alice)).thenReturn(true);
        givenCatalog();
        givenPurchases(
                bought(alice, dune, emma),
                bought(bob, dune, emma, hobbit),   // similarity 2/3 -> Hobbit 0.667
                bought(carol, dune, ulysses),      // similarity 1/3 -> Ulysses 0.333
                bought(dave, orwell));             // similarity 0   -> 1984 not recommended

        List<Book> result = recommendationService.recommendFor(alice, 5);

        assertEquals(List.of(hobbit, ulysses), result);
    }

    @Test
    void scoresAddUpAcrossUsers() {
        when(userRepo.existsById(alice)).thenReturn(true);
        givenCatalog();
        givenPurchases(
                bought(alice, dune, emma),
                bought(bob, dune, emma, hobbit),        // Hobbit +2/3
                bought(carol, dune, ulysses),           // Ulysses +1/3
                bought(dave, emma, dune, ulysses, orwell)); // sim 2/4: Ulysses +1/2, 1984 +1/2

        // Ulysses = 1/3 + 1/2 = 0.833 > Hobbit 0.667 > 1984 0.5
        List<Book> result = recommendationService.recommendFor(alice, 5);

        assertEquals(List.of(ulysses, hobbit, orwell), result);
    }

    @Test
    void returnsAtMostLimitBooks() {
        when(userRepo.existsById(alice)).thenReturn(true);
        givenCatalog();
        givenPurchases(
                bought(alice, dune),
                bought(bob, dune, emma, hobbit, ulysses, orwell));

        assertEquals(2, recommendationService.recommendFor(alice, 2).size());
    }
}
