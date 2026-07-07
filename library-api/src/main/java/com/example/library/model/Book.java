package com.example.library.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * The central model for all JSONUnit demonstrations.
 *
 * Field breakdown by learning phase:
 *   id          → Phase 1 (exact, fixed), Phase 2 (${json-unit.ignore}), Phase 4 (any-string), Phase 5 (custom UUID matcher)
 *   title       → Phase 1 (exact), Phase 3 (IGNORING_EXTRA_FIELDS)
 *   author      → Phase 1 (nested object matching)
 *   genres      → Phase 3 (IGNORING_ARRAY_ORDER)
 *   isbn        → Phase 3 (TREATING_NULL_AS_ABSENT — Book 3 has isbn=null)
 *   createdAt   → Phase 2 (${json-unit.ignore}), Phase 5 (custom RecentTimestampMatcher)
 *   updatedAt   → same as createdAt
 *   createdBy   → Phase 6 (parameterized contextValueMatcher, mirrors BOOST's dynamicValueMatcher)
 *   rating      → Phase 4 (${json-unit.any-number})
 *   available   → Phase 4 (${json-unit.any-boolean})
 */
// isbn is serialized even when null — needed for Phase 3 TREATING_NULL_AS_ABSENT demo
@JsonInclude(JsonInclude.Include.ALWAYS)
public class Book {

    private String id;
    private String title;
    private Author author;
    private List<String> genres;
    private String publishedAt;
    private String createdAt;
    private String updatedAt;
    private String createdBy;
    private Double rating;
    private Boolean available;
    private String isbn; // intentionally nullable

    public Book() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Author getAuthor() { return author; }
    public void setAuthor(Author author) { this.author = author; }

    public List<String> getGenres() { return genres; }
    public void setGenres(List<String> genres) { this.genres = genres; }

    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public Boolean getAvailable() { return available; }
    public void setAvailable(Boolean available) { this.available = available; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
}

