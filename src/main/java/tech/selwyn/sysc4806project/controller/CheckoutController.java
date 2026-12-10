package tech.selwyn.sysc4806project.controller;

import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tech.selwyn.sysc4806project.dto.OrderDto;
import tech.selwyn.sysc4806project.dto.StockIssueDto;
import tech.selwyn.sysc4806project.service.CheckoutService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tech.selwyn.sysc4806project.security.AmazinUserDetails;

/**
 * REST endpoints for the simulated checkout and a user's order history.
 */

@RestController
@AllArgsConstructor
@RequestMapping("/api")
public class CheckoutController {
    private final CheckoutService checkoutService;

    @GetMapping("/checkout/{userId}/validate")
    public ResponseEntity<List<StockIssueDto>> validate(@PathVariable UUID userId) {
        return ResponseEntity.ok(checkoutService.validate(userId));
    }

    @PostMapping("/checkout/{userId}")
    public ResponseEntity<OrderDto> checkout(@PathVariable UUID userId) {
        OrderDto order = checkoutService.checkout(userId);
        return ResponseEntity
                .created(URI.create("/api/orders/" + userId + "/" + order.id()))
                .body(order);
    }

    /**
     * Retrieves past orders for the specified user.
     * Only the account owner may access them.
     */
    @GetMapping("/orders/{userId}")
    public ResponseEntity<List<OrderDto>> getOrders(
            @PathVariable UUID userId,
            @AuthenticationPrincipal AmazinUserDetails currentUser) {

        requireOwner(userId, currentUser);

        return ResponseEntity.ok(
                checkoutService.getOrderHistory(userId)
        );
    }

    /**
     * Retrieves an individual order belonging to the current user.
     */
    @GetMapping("/orders/{userId}/{orderId}")
    public ResponseEntity<OrderDto> getOrder(
            @PathVariable UUID userId,
            @PathVariable UUID orderId,
            @AuthenticationPrincipal AmazinUserDetails currentUser) {

        requireOwner(userId, currentUser);

        return ResponseEntity.ok(
                checkoutService.getOrder(userId, orderId)
        );
    }


    /**
     * Retrieves the logged-in user's past orders.
     */
    @GetMapping("/orders/me")
    public ResponseEntity<List<OrderDto>> getMyOrders(
            @AuthenticationPrincipal AmazinUserDetails currentUser) {

        return ResponseEntity.ok(
                checkoutService.getOrderHistory(currentUser.getId())
        );
    }

    /**
     * Prevents users from retrieving another customer's orders.
     */
    private void requireOwner(
            UUID userId,
            AmazinUserDetails currentUser) {

        if (!currentUser.getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another user's orders"
            );
        }
    }
}
