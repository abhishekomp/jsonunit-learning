package com.example.library.model;

import java.util.List;

/**
 * Request body for POST /api/books.
 * The caller provides title, authorName, etc.
 * The API generates id, createdAt, updatedAt, and reads createdBy from the X-User-Id header.
 */
public class CreateBookRequest {

    private String title;
    private String authorName;
    private List<String> genres;
    private String publishedAt;
    private Double rating;
    private String isbn;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public List<String> getGenres() { return genres; }
    public void setGenres(List<String> genres) { this.genres = genres; }

    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
}

