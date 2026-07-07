package com.example.library.controller;

import com.example.library.model.Book;
import com.example.library.model.CreateBookRequest;
import com.example.library.service.BookService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing the Library API endpoints.
 *
 * Endpoints:
 *   GET  /api/books        → returns all books (pre-seeded list)
 *   GET  /api/books/{id}   → returns a single book by UUID
 *   POST /api/books        → creates a new book (generates id, createdAt, updatedAt)
 *
 * The X-User-Id header controls the createdBy field — essential for the
 * Phase 6 parameterized matcher demonstration (mirrors BOOST's dynamicValueMatcher).
 */
@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public List<Book> getAllBooks() {
        return bookService.getAllBooks();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Book> getBookById(@PathVariable String id) {
        return bookService.getBookById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Creates a book. The caller passes X-User-Id header to simulate an authenticated user.
     * This is how the BOOST project associates a user identity with a created/modified record.
     *
     * In Phase 6 tests the caller stores the userId in TestContext before making this call,
     * then uses ${json-unit.matches:contextValueMatcher}CREATED_BY_USER in the expected JSON.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Book createBook(
            @RequestBody CreateBookRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "ANONYMOUS_USER") String userId) {
        return bookService.createBook(request, userId);
    }
}

