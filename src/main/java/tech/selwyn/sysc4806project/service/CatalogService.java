package tech.selwyn.sysc4806project.service;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.selwyn.sysc4806project.cache.BookCacheInvalidator;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.repository.BookRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@Service
public class CatalogService {
    private final BookRepository bookRepository;
    private final BookCacheInvalidator bookCacheInvalidator;

    public CatalogService(BookRepository bookRepository, BookCacheInvalidator bookCacheInvalidator) {
        this.bookRepository = bookRepository;
        this.bookCacheInvalidator = bookCacheInvalidator;
    }

    /**
     * Adds a new book to the catalogue.
     * Flushes now so a duplicate ISBN fails here as a DataIntegrityViolationException.
     */
    @Transactional
    public Book createBook(Book book) {
        Book saved = bookRepository.saveAndFlush(book);
        bookCacheInvalidator.evictBook(saved.getId());
        return saved;
    }

    /**
     * Applies the changes to an existing book and saves it.
     * Returns empty if no book has this id.
     */
    @Transactional
    public Optional<Book> updateBook(UUID id, Consumer<Book> changes) {
        Optional<Book> existing = bookRepository.findById(id);
        existing.ifPresent(book -> {
            changes.accept(book);
            bookRepository.saveAndFlush(book);
            bookCacheInvalidator.evictBook(id);
        });
        return existing;
    }

    /**
     * Deletes a book. Throws DataIntegrityViolationException if a cart or order still uses it.
     */
    @Transactional
    public void deleteBook(UUID id) {
        bookRepository.deleteById(id);
        bookRepository.flush();
        bookCacheInvalidator.evictBook(id);
    }

    /**
     * Returns all books in the repository
     */
    @Cacheable("books")
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    /**
     * Returns a book by its ID
     */
    @Cacheable(value = "bookDetails", key = "#id", unless = "#result == null")
    public Optional<Book> getBookById(UUID id) {
        return bookRepository.findById(id);
    }

    public List<Book> searchBooks(String search, boolean inStockOnly, boolean sortByPrice) {
        Sort sort = sortByPrice ? Sort.by(Sort.Direction.ASC, "price") : Sort.unsorted();

        return bookRepository.searchCatalog(search, inStockOnly, sort);
    }
}