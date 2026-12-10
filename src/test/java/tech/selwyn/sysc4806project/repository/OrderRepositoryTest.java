package tech.selwyn.sysc4806project.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.model.Order;
import tech.selwyn.sysc4806project.model.OrderItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks the purchase-history query used by the recommendation service.
 */
@DataJpaTest(properties = {
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class OrderRepositoryTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private EntityManager entityManager;

    private Book saveBook(String isbn, String title) {
        Book book = Book.builder()
                .isbn(isbn)
                .title(title)
                .author("Test Author")
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build();
        entityManager.persist(book);
        return book;
    }

    private void saveOrder(UUID userId, Book... books) {
        Order order = Order.builder()
                .userId(userId)
                .createdAt(Instant.now())
                .total(new BigDecimal("10.00"))
                .build();
        for (Book book : books) {
            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .book(book)
                    .title(book.getTitle())
                    .unitPrice(book.getPrice())
                    .quantity(1)
                    .build());
        }
        orderRepository.save(order);
    }

    @Test
    void findAllUserBookPurchasesReturnsDistinctUserBookPairs() {
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        Book dune = saveBook("9780000000001", "Dune");
        Book emma = saveBook("9780000000002", "Emma");

        saveOrder(alice, dune, emma);
        saveOrder(alice, dune);          // Dune bought again: must not create a duplicate pair
        saveOrder(bob, emma);
        entityManager.flush();

        List<UserBookPurchase> purchases = orderRepository.findAllUserBookPurchases();

        assertEquals(3, purchases.size());
        assertTrue(purchases.contains(new UserBookPurchase(alice, dune.getId())));
        assertTrue(purchases.contains(new UserBookPurchase(alice, emma.getId())));
        assertTrue(purchases.contains(new UserBookPurchase(bob, emma.getId())));
    }

    @Test
    void findAllUserBookPurchasesIsEmptyWithNoOrders() {
        assertTrue(orderRepository.findAllUserBookPurchases().isEmpty());
    }
}
