@phase1
Feature: Phase 1 - Basic JSON Assertion with JSONUnit
  # ─────────────────────────────────────────────────────────────────────────────
  # CONCEPT: assertThatJson(actual).isEqualTo(expected)
  # ─────────────────────────────────────────────────────────────────────────────
  # JSONUnit is essentially a "smart assertEquals for JSON".
  # Unlike string comparison, it parses both sides as JSON trees so:
  #   - Key ordering doesn't matter
  #   - Whitespace is ignored
  #   - Numbers like 4.20 and 4.2 are equal
  #   - On failure it tells you EXACTLY which JSON path differs
  #
  # This phase uses Books 1 and 2 which have FIXED UUIDs and FIXED timestamps —
  # making exact comparison possible.
  #
  # PREREQUISITE: library-api must be running (cd library-api && mvn spring-boot:run)
  # ─────────────────────────────────────────────────────────────────────────────

  Scenario: Compare a complete book response with exact JSON matching
    # assertThatJson(actual).isEqualTo(expected)
    # The docstring below IS the expected JSON. JSONUnit parses it and compares
    # it field-by-field against the actual API response.
    When I request the book with id "11111111-1111-1111-1111-111111111111"
    Then the response status should be 200
    And the response should exactly match:
      """
      {
        "id":          "11111111-1111-1111-1111-111111111111",
        "title":       "The Great Gatsby",
        "author": {
          "id":   "aa111111-aaaa-1111-aaaa-111111111111",
          "name": "F. Scott Fitzgerald"
        },
        "genres":      ["Classic", "Novel", "Literary Fiction"],
        "publishedAt": "1925-04-10T00:00:00Z",
        "rating":      4.2,
        "available":   true,
        "isbn":        "978-0-7432-7356-5",
        "createdAt":   "2024-01-15T10:30:00Z",
        "updatedAt":   "2024-01-15T10:30:00Z",
        "createdBy":   "SYSTEM_ADMIN"
      }
      """

  Scenario: Key ordering in expected JSON does not matter
    # JSONUnit compares JSON trees, not strings.
    # The expected JSON below has keys in a DIFFERENT order than the API returns them
    # — but the assertion still passes.
    When I request the book with id "22222222-2222-2222-2222-222222222222"
    Then the response status should be 200
    And the response should exactly match:
      """
      {
        "createdBy":   "SYSTEM_ADMIN",
        "rating":      4.7,
        "title":       "1984",
        "isbn":        "978-0-451-52493-5",
        "available":   true,
        "updatedAt":   "2024-01-15T10:30:00Z",
        "createdAt":   "2024-01-15T10:30:00Z",
        "publishedAt": "1949-06-08T00:00:00Z",
        "genres":      ["Dystopian", "Science Fiction", "Political Fiction"],
        "author": {
          "name": "George Orwell",
          "id":   "bb222222-bbbb-2222-bbbb-222222222222"
        },
        "id": "22222222-2222-2222-2222-222222222222"
      }
      """

  Scenario: Navigate into nested JSON with inPath() to assert a single field
    # assertThatJson(json).inPath("$.author.name").isEqualTo(...)
    # Useful when you only want to verify one deeply nested field.
    When I request the book with id "11111111-1111-1111-1111-111111111111"
    Then the response status should be 200
    And the JSON field "title" should be "The Great Gatsby"
    And the JSON field "author.name" should be "F. Scott Fitzgerald"
    And the JSON field "rating" should be 4.2

