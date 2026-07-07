@phase5
Feature: Phase 5 - Custom Hamcrest Matchers
  # ─────────────────────────────────────────────────────────────────────────────
  # CONCEPT: writing your own matchers and registering them with .withMatcher()
  # ─────────────────────────────────────────────────────────────────────────────
  # When built-in placeholders (Phase 4) are not powerful enough, you write
  # a class that extends org.hamcrest.BaseMatcher<T> and contains your own
  # domain logic.
  #
  # STEPS:
  #   1. Create class MyMatcher extends BaseMatcher<Object>
  #   2. Override boolean matches(Object actual)    ← your logic here
  #   3. Override void describeTo(Description d)   ← describes EXPECTED value
  #   4. Override void describeMismatch(Object, Description d)  ← error message
  #   5. Register: assertThatJson(actual).withMatcher("myName", new MyMatcher())
  #   6. Use in expected JSON: "${json-unit.matches:myName}"
  #
  # This phase introduces two custom matchers:
  #
  #   UuidMatcher          ("isValidUuid")
  #     Checks value is a properly formatted UUID using regex.
  #     Better than ${json-unit.regex}[...] because the regex is encapsulated
  #     in one place and reusable across many test files.
  #
  #   RecentTimestampMatcher  ("isRecentTimestamp")
  #     Checks value is an ISO-8601 timestamp generated within the last 5 minutes.
  #     This is impossible to express with ${json-unit.regex} — you need real logic.
  #
  # The expected JSON is stored in a FILE (not a docstring).
  # This mirrors the BOOST pattern where expected JSONs live under:
  #   src/test/resources/.../expected/D169DC00111_SUBJECTS.json
  #
  # BOOST equivalents:
  #   isUUID          → UuidMatcher (commons-test-approvals)
  #   isRecentTimestamp → TimestampRunningPeriodMatcher
  #   Registration    → JsonDynamicValuesAssertionService.withMatcher(...)
  # ─────────────────────────────────────────────────────────────────────────────

  Scenario: Use custom UuidMatcher and RecentTimestampMatcher on a POST response
    # The expected JSON is loaded from a file (see expected/phase5/create-book-response.json).
    # That file uses:
    #   "${json-unit.matches:isValidUuid}"       for id and author.id
    #   "${json-unit.matches:isRecentTimestamp}" for createdAt and updatedAt
    When I create a book with title "Effective Java" by author "Joshua Bloch"
    Then the response status should be 201
    And the response should match the Phase 5 expected file "expected/phase5/create-book-response.json"

