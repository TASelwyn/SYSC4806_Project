package tech.selwyn.sysc4806project.controller;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tech.selwyn.sysc4806project.dto.BookDto;
import tech.selwyn.sysc4806project.service.RecommendationService;

import java.util.List;
import java.util.UUID;

/**
 * REST API for book recommendations based on purchase history.
 */
@RestController
@AllArgsConstructor
@RequestMapping("/api/users")
public class RecommendationController {
    private static final int MAX_LIMIT = 20;

    private final RecommendationService recommendationService;

    /**
     * GET /api/users/{userId}/recommendations?limit=5
     * Returns up to `limit` recommended books, best match first.
     */
    @GetMapping("/{userId}/recommendations")
    public ResponseEntity<List<BookDto>> getRecommendations(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "" + RecommendationService.DEFAULT_LIMIT) int limit) {

        if (limit < 1 || limit > MAX_LIMIT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "limit must be between 1 and " + MAX_LIMIT);
        }

        List<BookDto> books = recommendationService.recommendFor(userId, limit).stream()
                .map(BookDto::from)
                .toList();
        return ResponseEntity.ok(books);
    }
}
