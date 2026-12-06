package tech.selwyn.sysc4806project.service;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.repository.BookRepository;
import tech.selwyn.sysc4806project.repository.OrderRepository;
import tech.selwyn.sysc4806project.repository.UserBookPurchase;
import tech.selwyn.sysc4806project.repository.UserRepository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Recommends books using Jaccard similarity on purchase history.
 *
 * 1. Build each user's set of purchased books.
 * 2. Compare the target user's set with every other user's set:
 *    similarity = |A ∩ B| / |A ∪ B|  (0 = nothing in common, 1 = identical).
 * 3. Each book a similar user bought, that the target user hasn't,
 *    scores that user's similarity. Scores add up across users.
 * 4. Return the highest scoring books.
 */
@Service
@AllArgsConstructor
public class RecommendationService {
    public static final int DEFAULT_LIMIT = 5;

    private final OrderRepository orderRepo;
    private final UserRepository userRepo;
    private final BookRepository bookRepo;

    /**
     * Top recommended books for a user, best first and Empty if the user has no orders
     *
     * @throws ResponseStatusException 404 if the user doesn't exist
     */
    @Transactional(readOnly = true)
    public List<Book> recommendFor(UUID userId, int limit) {
        if (!userRepo.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        Map<UUID, Set<UUID>> booksByUser = groupByUser(orderRepo.findAllUserBookPurchases());
        Set<UUID> myBooks = booksByUser.getOrDefault(userId, Set.of());
        if (myBooks.isEmpty()) {
            return List.of();
        }

        Map<UUID, Double> scores = new HashMap<>();
        for (Map.Entry<UUID, Set<UUID>> other : booksByUser.entrySet()) {
            if (other.getKey().equals(userId)) {
                continue;
            }
            double similarity = jaccard(myBooks, other.getValue());
            if (similarity == 0) {
                continue;
            }
            for (UUID bookId : other.getValue()) {
                if (!myBooks.contains(bookId)) {
                    scores.merge(bookId, similarity, Double::sum);
                }
            }
        }


        Comparator<Map.Entry<UUID, Double>> byScoreDesc =
                Map.Entry.<UUID, Double>comparingByValue().reversed()
                        .thenComparing(Map.Entry::getKey);

        List<UUID> topIds = scores.entrySet().stream()
                .sorted(byScoreDesc)
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();


        Map<UUID, Book> booksById = bookRepo.findAllById(topIds).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));

        return topIds.stream()
                .map(booksById::get)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Jaccard similarity of two sets: shared items / all distinct items.
     */
    static double jaccard(Set<UUID> a, Set<UUID> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        Set<UUID> shared = new HashSet<>(a);
        shared.retainAll(b);
        int union = a.size() + b.size() - shared.size();
        return (double) shared.size() / union;
    }

    /**
     * Turns (user, book) rows into userId -> set of bookIds.
     */
    private static Map<UUID, Set<UUID>> groupByUser(List<UserBookPurchase> purchases) {
        return purchases.stream().collect(Collectors.groupingBy(
                UserBookPurchase::userId,
                Collectors.mapping(UserBookPurchase::bookId, Collectors.toSet())));
    }
}
