@phase4
Feature: Phase 4 - Built-in Type Matchers
  # ─────────────────────────────────────────────────────────────────────────────
  # CONCEPT: ${json-unit.any-*} and ${json-unit.regex} built-in placeholders
  # ─────────────────────────────────────────────────────────────────────────────
  # JSONUnit ships with type-check placeholders that you embed directly in
  # the expected JSON — no registration required.
  #
  # AVAILABLE PLACEHOLDERS:
  #
  #   ${json-unit.any-string}      Any non-null string value
  #   ${json-unit.any-number}      Any numeric value (int, long, double, BigDecimal…)
  #   ${json-unit.any-boolean}     Either true or false
  #   ${json-unit.ignore}          Any value of any type (seen in Phase 2)
  #   ${json-unit.ignore-element}  Field absent or any value (seen in Phase 2)
  #   ${json-unit.regex}[pattern]  Value matches the Java regex pattern
  #
  # WHEN TO USE built-ins vs custom matchers (Phase 5):
  #   Built-in → quick type-safety check: "is this a string?", "is this a number?"
  #   Custom   → domain logic: "is this a valid UUID?", "is this a recent timestamp?"
  #
  # Note: these placeholders require NO .withMatcher() registration.
  # ─────────────────────────────────────────────────────────────────────────────

  Scenario: Use any-string, any-number, any-boolean for dynamically created book fields
    # POST creates a book with random id/author.id and current timestamps.
    # We use built-in type matchers to verify the TYPES are correct without
    # knowing the exact values.
    When I create a book with title "Clean Code" by author "Robert C. Martin"
    Then the response status should be 201
    And the response should match using built-in type matchers:
      """
      {
        "id":        "${json-unit.any-string}",
        "title":     "Clean Code",
        "author": {
          "id":   "${json-unit.any-string}",
          "name": "Robert C. Martin"
        },
        "genres":      ["Fiction", "Adventure"],
        "publishedAt": "2023-06-01T00:00:00Z",
        "createdAt":   "${json-unit.any-string}",
        "updatedAt":   "${json-unit.any-string}",
        "createdBy":   "${json-unit.any-string}",
        "rating":      "${json-unit.any-number}",
        "available":   "${json-unit.any-boolean}",
        "isbn":        "${json-unit.ignore-element}"
      }
      """

  Scenario: Use ${json-unit.regex} to validate field format
    # ${json-unit.regex}[pattern] checks that the string value matches a Java regex.
    # Here we verify:
    #   - id matches UUID format
    #   - publishedAt matches ISO-8601 date format
    When I create a book with title "The Pragmatic Programmer" by author "David Thomas"
    Then the response status should be 201
    And the response should match using built-in type matchers:
      """
      {
        "id":    "${json-unit.regex}[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
        "title": "The Pragmatic Programmer",
        "author": {
          "id":   "${json-unit.regex}[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
          "name": "David Thomas"
        },
        "genres":      ["Fiction", "Adventure"],
        "publishedAt": "${json-unit.regex}\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z",
        "createdAt":   "${json-unit.any-string}",
        "updatedAt":   "${json-unit.any-string}",
        "createdBy":   "${json-unit.any-string}",
        "rating":      "${json-unit.any-number}",
        "available":   "${json-unit.any-boolean}",
        "isbn":        "${json-unit.ignore-element}"
      }
      """
    # ↑ Limitation: ${json-unit.regex} checks the string format but not semantics.
    #   It can't verify "is this timestamp RECENT?".
    #   For that, you need a custom matcher → see Phase 5.

