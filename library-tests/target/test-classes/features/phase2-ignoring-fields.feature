@phase2
Feature: Phase 2 - Ignoring Dynamic Fields
  # ─────────────────────────────────────────────────────────────────────────────
  # CONCEPT: ${json-unit.ignore}  and  ${json-unit.ignore-element}
  # ─────────────────────────────────────────────────────────────────────────────
  # THE PROBLEM:
  #   POST /api/books generates a random UUID for "id" and sets "createdAt" /
  #   "updatedAt" to the current timestamp.  You cannot predict these values in
  #   the expected JSON → exact matching (Phase 1) breaks.
  #
  # THE SOLUTION — JSONUnit ignore placeholders:
  #
  #   "${json-unit.ignore}"
  #     Put this as the VALUE in your expected JSON.
  #     JSONUnit verifies the KEY exists in the actual response but skips the
  #     value comparison entirely.
  #     → Field MUST be present, value is irrelevant.
  #
  #   "${json-unit.ignore-element}"
  #     Put this as the VALUE for a key you want to skip completely.
  #     JSONUnit ignores the key AND value — the field doesn't even need to
  #     exist in the actual response.
  #     → Field may be absent OR present, doesn't matter either way.
  #
  # BOOST EXAMPLES (D169DC00111_SUBJECTS.json):
  #   "prev":    "${json-unit.ignore}"   ← paging URL exists but value not checked
  #   "next":    "${json-unit.ignore}"   ← same
  #   "eventId": "${json-unit.ignore}"   ← event ID exists but value not checked
  # ─────────────────────────────────────────────────────────────────────────────

  Scenario: Use ${json-unit.ignore} to skip dynamic fields in a POST response
    # When we create a new book, the API generates:
    #   id        → random UUID, e.g. "f3a1b2c4-..."
    #   createdAt → current time, e.g. "2026-06-26T10:30:00.123456789Z"
    #   updatedAt → same as createdAt
    #   author.id → another random UUID
    #
    # We use "${json-unit.ignore}" as a placeholder for these fields.
    # Everything else (title, author.name, genres, rating…) is checked exactly.
    When I create a book with title "Effective Java" by author "Joshua Bloch"
    Then the response status should be 201
    And the response should match ignoring dynamic fields:
      """
      {
        "id":        "${json-unit.ignore}",
        "title":     "Effective Java",
        "author": {
          "id":   "${json-unit.ignore}",
          "name": "Joshua Bloch"
        },
        "genres":      ["Fiction", "Adventure"],
        "publishedAt": "2023-06-01T00:00:00Z",
        "createdAt":   "${json-unit.ignore}",
        "updatedAt":   "${json-unit.ignore}",
        "createdBy":   "ANONYMOUS_USER",
        "rating":      4.5,
        "available":   true,
        "isbn":        "${json-unit.ignore-element}"
      }
      """
    # ↑ Note "isbn" uses ignore-element because it is null in the response.
    #   If we used "${json-unit.ignore}", JSONUnit would still expect the key to
    #   exist — but Jackson serialises null by default so it IS there.
    #   Either would work here, but ignore-element is safer for optional fields.

  Scenario: Contrast - ${json-unit.ignore} vs ${json-unit.ignore-element}
    # This scenario highlights the difference between the two placeholders.
    # Book 3 has isbn = null in the response.
    When I request the book with id "33333333-3333-3333-3333-333333333333"
    Then the response status should be 200
    And the response should match ignoring dynamic fields:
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
        "available":   false,
        "isbn":        "${json-unit.ignore-element}"
      }
      """
    # isbn is null in the response. Using ignore-element means we don't care
    # whether isbn is null, missing, or any other value.
    # TIP: See Phase 3 for a cleaner way to handle null with TREATING_NULL_AS_ABSENT.

