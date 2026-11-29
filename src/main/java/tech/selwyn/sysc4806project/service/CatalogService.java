package tech.selwyn.sysc4806project.service;

import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import tech.selwyn.sysc4806project.model.Book;
import tech.selwyn.sysc4806project.repository.BookRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@CacheConfig(cacheManager = "caffeineCacheManager")
public class CatalogService {
    private final BookRepository bookRepository;

    public CatalogService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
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