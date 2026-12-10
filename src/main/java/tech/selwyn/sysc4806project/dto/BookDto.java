package tech.selwyn.sysc4806project.dto;

import tech.selwyn.sysc4806project.model.Book;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Short public view of a book, used by the recommendations API.
 */
public record BookDto(UUID id, String title, String author, BigDecimal price, String imageUrl) {

    public static BookDto from(Book book) {
        return new BookDto(book.getId(), book.getTitle(), book.getAuthor(),
                book.getPrice(), book.getImageUrl());
    }
}
