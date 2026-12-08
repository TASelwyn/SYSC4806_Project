package tech.selwyn.sysc4806project.controller;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tech.selwyn.sysc4806project.model.Book;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tech.selwyn.sysc4806project.service.CatalogService;

import java.util.UUID;

/**
 * Admin API for adding, editing and deleting books. Admins only.
 * Bad input gives 400, a duplicate ISBN or a book still in a cart/order gives 409.
 */
@RestController
@RequestMapping("/api/admin/books")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final CatalogService catalogService;
    private final ObjectMapper objectMapper;

    public AdminController(CatalogService catalogService, ObjectMapper objectMapper) {
        this.catalogService = catalogService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ResponseEntity<Book> createBook(@Valid @RequestBody Book book) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createBook(book));
    }

    /** Changes only the fields present in the JSON; the rest keep their values. */
    @PatchMapping("/{id}")
    public ResponseEntity<Book> updateBook(@PathVariable UUID id, @RequestBody JsonNode changes) {
        return ResponseEntity.of(catalogService.updateBook(id,
                book -> objectMapper.readerForUpdating(book).readValue(changes)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable UUID id) {
        catalogService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }

    /** Duplicate ISBN, or deleting a book that carts/order history still point at. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void conflict() {
    }

    /** A field with the wrong type, or an edit that breaks Book's validation (checked when it is saved). */
    @ExceptionHandler({JacksonException.class, ConstraintViolationException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void badInput() {
    }
}
