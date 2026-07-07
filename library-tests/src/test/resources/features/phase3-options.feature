@phase3
Feature: Phase 3 - JSONUnit Options
  # ─────────────────────────────────────────────────────────────────────────────
  # CONCEPT: .when(Option.XYZ) — configuring HOW the comparison is done
  # ─────────────────────────────────────────────────────────────────────────────
  # Options are passed to the .when() builder method.
  # Multiple options can be combined: .when(OPT_A, OPT_B, OPT_C)
  #
  # KEY OPTIONS:
  #
  #   IGNORING_ARRAY_ORDER
  #     Arrays are compared as sets. Element position is ignored.
  #     Useful when the API may return list items in non-deterministic order
  #     (e.g. due to database ordering, parallel processing, etc.)
  #
  #   TREATING_NULL_AS_ABSENT
  #     A null field in the actual JSON is treated the same as if the field
  #     did not exist at all.  The expected JSON can simply omit the field.
  #     Useful for optional fields that may be null.
  #
  #   IGNORING_EXTRA_FIELDS
  #     The actual JSON may have MORE fields than the expected JSON.  Extra
  #     fields in actual are silently ignored.  You write a "partial" expected
  #     JSON containing only the fields you care about.
  #
  # BOOST usage (JsonDynamicValuesAssertionService.java):
  #   assertThatJson(actualResponse)
  #       .when(TREATING_NULL_AS_ABSENT)
  #       .when(IGNORING_ARRAY_ORDER)
  #       ...
  # ─────────────────────────────────────────────────────────────────────────────

  Scenario: IGNORING_ARRAY_ORDER - genres array can be in any order
    # The API stores genres as ["Classic", "Novel", "Literary Fiction"].
    # Our expected JSON lists them in a DIFFERENT order.
    # Without the option, JSONUnit would fail.  With it, both sides are treated
    # as sets and the assertion passes.
    When I request the book with id "11111111-1111-1111-1111-111111111111"
    Then the response status should be 200
    And the response should match ignoring array order:
      """
      {
        "id":          "11111111-1111-1111-1111-111111111111",
        "title":       "The Great Gatsby",
        "author": {
          "id":   "aa111111-aaaa-1111-aaaa-111111111111",
          "name": "F. Scott Fitzgerald"
        },
        "genres":      ["Literary Fiction", "Classic", "Novel"],
        "publishedAt": "1925-04-10T00:00:00Z",
        "rating":      4.2,
        "available":   true,
        "isbn":        "978-0-7432-7356-5",
        "createdAt":   "2024-01-15T10:30:00Z",
        "updatedAt":   "2024-01-15T10:30:00Z",
        "createdBy":   "SYSTEM_ADMIN"
      }
      """

  Scenario: TREATING_NULL_AS_ABSENT - omit null fields from expected JSON
    # Book 3 (To Kill a Mockingbird) has isbn = null in the actual response.
    # Our expected JSON completely omits the "isbn" key.
    # With TREATING_NULL_AS_ABSENT, null == absent → the assertion passes.
    When I request the book with id "33333333-3333-3333-3333-333333333333"
    Then the response status should be 200
    And the response should match treating null as absent:
      """
      {
        "id":          "33333333-3333-3333-3333-333333333333",
        "title":       "To Kill a Mockingbird",
        "author": {
          "id":   "cc333333-cccc-3333-cccc-333333333333",
          "name": "Harper Lee"
        },
        "genres":      ["Southern Gothic", "Bildungsroman"],
        "publishedAt": "1960-07-11T00:00:00Z",
        "createdAt":   "2024-01-15T10:30:00Z",
        "updatedAt":   "2024-01-15T10:30:00Z",
        "createdBy":   "SYSTEM_ADMIN",
        "rating":      4.8,
        "available":   false
      }
      """
    # Notice: no "isbn" in the expected JSON, but the actual response has "isbn": null.
    # This passes because TREATING_NULL_AS_ABSENT treats null as if the key were absent.

  Scenario: IGNORING_EXTRA_FIELDS - write partial expected JSON (only what you care about)
    # The actual response has 10+ fields.
    # Our expected JSON only specifies "title" and "author.name".
    # With IGNORING_EXTRA_FIELDS, the other 8+ fields are silently ignored.
    # This is great for "smoke check" scenarios where you only care about key fields.
    When I request the book with id "22222222-2222-2222-2222-222222222222"
    Then the response status should be 200
    And the response should match ignoring extra fields:
      """
      {
        "title": "1984",
        "author": {
          "name": "George Orwell"
        }
      }
      """

  Scenario: Combining all three options - the real-world BOOST style
    # In practice you often combine options.
    # BOOST uses TREATING_NULL_AS_ABSENT + IGNORING_ARRAY_ORDER on every assertion.
    # Here we combine all three to write a flexible partial assertion.
    # Note: IGNORING_EXTRA_FIELDS applies to JSON objects (skips extra keys).
    #       For arrays, you would also add IGNORING_EXTRA_ARRAY_ITEMS.
    #       In this scenario we list all 3 genres but in a different order
    #       to show IGNORING_ARRAY_ORDER + IGNORING_EXTRA_FIELDS working together.
    When I request the book with id "11111111-1111-1111-1111-111111111111"
    Then the response status should be 200
    And the response should match with combined options:
      """
      {
        "title":  "The Great Gatsby",
        "genres": ["Literary Fiction", "Classic", "Novel"]
      }
      """
    # Only "title" and "genres" are listed — IGNORING_EXTRA_FIELDS ignores all
    # other fields (id, author, rating, isbn, createdAt, etc.).
    # The genres are listed in a different order — IGNORING_ARRAY_ORDER handles that.
    # isbn is null in a different book — not relevant here but TREATING_NULL_AS_ABSENT
    # would handle that when verifying Book 3.

