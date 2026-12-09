package tech.selwyn.sysc4806project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tech.selwyn.sysc4806project.model.Order;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for completed order
 */

public interface OrderRepository extends JpaRepository<Order, UUID> {
    /**
     * Retrieves all past orders for a user, newest first.
     * Includes order items and their associated books.
     *
     * @param userId ID of the user
     * @return List of previous orders
     */
    @EntityGraph(attributePaths = {"items", "items.book"})
    List<Order> findByUserIdOrderByCreatedAtDesc(UUID userId);

    /**
     * One order, only if it belongs to the given user */
    Optional<Order> findByIdAndUserId(UUID id, UUID userId);

    /**
     * Every (user, book) purchase pair across all orders, without duplicates.
     * Used by the recommendation service to build each user's set of purchased books.
     */
    @Query("""
            SELECT DISTINCT new tech.selwyn.sysc4806project.repository.UserBookPurchase(o.userId, i.book.id)
            FROM Order o JOIN o.items i
            """)
    List<UserBookPurchase> findAllUserBookPurchases();
}
