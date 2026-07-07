package com.example.library.model;

/**
 * Represents a book author.
 * Embedded inside Book — demonstrates nested JSON objects in assertions.
 */
public class Author {

    private String id;
    private String name;

    public Author() {}

    public Author(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

