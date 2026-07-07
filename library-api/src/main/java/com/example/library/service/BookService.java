package com.example.library.service;

import com.example.library.model.Author;
import com.example.library.model.Book;
import com.example.library.model.CreateBookRequest;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory book store.
 *
 * Pre-seeded with 3 books having FIXED UUIDs and FIXED timestamps — essential for
 * Phase 1 exact-matching tests (you need to predict the exact response).
 *
 * POST /api/books generates REAL UUIDs and REAL timestamps — needed for Phases 2–6
 * where we learn to handle dynamic/unpredictable values.
 */
@Service
public class BookService {

    private final Map<String, Book> books = new LinkedHashMap<>();

    @PostConstruct
    public void seed() {

        // ── Book 1: The Great Gatsby ──────────────────────────────────────────────────
        // Used in Phase 1 (exact matching) and Phase 3 (IGNORING_ARRAY_ORDER)
        Book b1 = new Book();
        b1.setId("11111111-1111-1111-1111-111111111111");
        b1.setTitle("The Great Gatsby");
        b1.setAuthor(new Author("aa111111-aaaa-1111-aaaa-111111111111", "F. Scott Fitzgerald"));
        b1.setGenres(List.of("Classic", "Novel", "Literary Fiction"));
        b1.setPublishedAt("1925-04-10T00:00:00Z");
        b1.setCreatedAt("2024-01-15T10:30:00Z");
        b1.setUpdatedAt("2024-01-15T10:30:00Z");
        b1.setCreatedBy("SYSTEM_ADMIN");
        b1.setRating(4.2);
        b1.setAvailable(true);
        b1.setIsbn("978-0-7432-7356-5");
        books.put(b1.getId(), b1);

        // ── Book 2: 1984 ──────────────────────────────────────────────────────────────
        // Used in Phase 1 (exact matching)
        Book b2 = new Book();
        b2.setId("22222222-2222-2222-2222-222222222222");
        b2.setTitle("1984");
        b2.setAuthor(new Author("bb222222-bbbb-2222-bbbb-222222222222", "George Orwell"));
        b2.setGenres(List.of("Dystopian", "Science Fiction", "Political Fiction"));
        b2.setPublishedAt("1949-06-08T00:00:00Z");
        b2.setCreatedAt("2024-01-15T10:30:00Z");
        b2.setUpdatedAt("2024-01-15T10:30:00Z");
        b2.setCreatedBy("SYSTEM_ADMIN");
        b2.setRating(4.7);
        b2.setAvailable(true);
        b2.setIsbn("978-0-451-52493-5");
        books.put(b2.getId(), b2);

        // ── Book 3: To Kill a Mockingbird ─────────────────────────────────────────────
        // isbn is intentionally null — needed for Phase 3 TREATING_NULL_AS_ABSENT demo
        // available is false — shows boolean fields
        Book b3 = new Book();
        b3.setId("33333333-3333-3333-3333-333333333333");
        b3.setTitle("To Kill a Mockingbird");
        b3.setAuthor(new Author("cc333333-cccc-3333-cccc-333333333333", "Harper Lee"));
        b3.setGenres(List.of("Southern Gothic", "Bildungsroman"));
        b3.setPublishedAt("1960-07-11T00:00:00Z");
        b3.setCreatedAt("2024-01-15T10:30:00Z");
        b3.setUpdatedAt("2024-01-15T10:30:00Z");
        b3.setCreatedBy("SYSTEM_ADMIN");
        b3.setRating(4.8);
        b3.setAvailable(false);
        b3.setIsbn(null); // ← intentionally null for Phase 3 demo
        books.put(b3.getId(), b3);
    }

    public List<Book> getAllBooks() {
        return new ArrayList<>(books.values());
    }

    public Optional<Book> getBookById(String id) {
        return Optional.ofNullable(books.get(id));
    }

    /**
     * Creates a new book with a GENERATED UUID and CURRENT timestamp.
     * The createdBy is taken from the X-User-Id request header (Phase 6 demo).
     */
    public Book createBook(CreateBookRequest request, String userId) {
        String id = UUID.randomUUID().toString();
        String now = Instant.now().toString(); // e.g. "2024-06-26T10:30:00.123456789Z"

        Book book = new Book();
        book.setId(id);
        book.setTitle(request.getTitle());
        book.setAuthor(new Author(UUID.randomUUID().toString(), request.getAuthorName()));
        book.setGenres(request.getGenres() != null ? request.getGenres() : List.of());
        book.setPublishedAt(request.getPublishedAt());
        book.setCreatedAt(now);
        book.setUpdatedAt(now);
        book.setCreatedBy(userId);
        book.setRating(request.getRating());
        book.setAvailable(true);
        book.setIsbn(request.getIsbn());

        books.put(id, book);
        return book;
    }
}

