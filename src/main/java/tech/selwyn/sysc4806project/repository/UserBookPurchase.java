package tech.selwyn.sysc4806project.repository;

import java.util.UUID;

/**
 * One row of purchase history: user has bought this book at least once.
 * Filled by OrderRepository.findAllUserBookPurchases().
 */
public record UserBookPurchase(UUID userId, UUID bookId) {
}
