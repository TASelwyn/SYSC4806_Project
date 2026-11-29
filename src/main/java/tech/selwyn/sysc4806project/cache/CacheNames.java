package tech.selwyn.sysc4806project.cache;

/**
 * Names of the book caches.
 */
public final class CacheNames {

    /** The full catalogue list, filled by CatalogService.getAllBooks. */
    public static final String BOOKS = "books";

    /** One book, keyed by its UUID, filled by CatalogService.getBookById. */
    public static final String BOOK_DETAILS = "bookDetails";

    private CacheNames() {
    }
}
