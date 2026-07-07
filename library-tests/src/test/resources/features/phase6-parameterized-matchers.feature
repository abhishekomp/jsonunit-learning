@phase6
Feature: Phase 6 - Parameterized Custom Matchers
  # ─────────────────────────────────────────────────────────────────────────────
  # CONCEPT: ParametrizedMatcher — passing a runtime parameter to a custom matcher
  # ─────────────────────────────────────────────────────────────────────────────
  # This is the most advanced JSONUnit feature and the pattern used by BOOST's
  # DynamicValueMatcher / TimestampRunningPeriodMatcher.
  #
  # PROBLEM:
  #   The "createdBy" field contains the user ID from the X-User-Id request header.
  #   The test CHOOSES which user ID to send, but the expected JSON file on disk
  #   cannot contain that value because it varies per environment / test run.
  #
  # SOLUTION — ParametrizedMatcher:
  #   "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
  #                                            ^^^^^^^^^^^^^^^^
  #                                            ← the PARAMETER passed to the matcher
  #
  #   How it works:
  #     1. Step stores value:  TestContext.set("CREATED_BY_USER", "api-tester-42")
  #     2. Expected JSON has:  "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
  #     3. At assertion time:  JSONUnit calls setParameter("CREATED_BY_USER") on the matcher
  #     4. Matcher reads:      TestContext.get("CREATED_BY_USER")  →  "api-tester-42"
  #     5. Matcher compares:   "api-tester-42" == actual "createdBy" value  →  ✓
  #
  # ─────────────────────────────────────────────────────────────────────────────
  # BOOST DIRECT EQUIVALENT:
  #
  #   Expected JSON (D169DC00111_SUBJECTS.json):
  #     "createdBy": "${json-unit.matches:dynamicValueMatcher}USER_ID:SERVICE_STUDY_ADMIN"
  #
  #   Here:  dynamicValueMatcher = ContextValueMatcher
  #          USER_ID:SERVICE_STUDY_ADMIN = the parameter key
  #          The matcher calls CucumberDynamicValueExtractService to resolve the
  #          actual user ID of SERVICE_STUDY_ADMIN from the authentication context.
  #
  # ─────────────────────────────────────────────────────────────────────────────

  Scenario: Verify the createdBy field matches the user ID sent in the request header
    # When I create a book "as user api-tester-42":
    #   → CommonSteps sends X-User-Id: api-tester-42
    #   → CommonSteps also calls TestContext.set("CREATED_BY_USER", "api-tester-42")
    #
    # The expected JSON file contains:
    #   "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
    #
    # At assertion time, ContextValueMatcher.setParameter("CREATED_BY_USER") reads
    # "api-tester-42" from TestContext and compares it to the actual "createdBy".
    When I create a book with title "Domain-Driven Design" by author "Eric Evans" as user "api-tester-42"
    Then the response status should be 201
    And the response should match the Phase 6 expected file "expected/phase6/create-book-response.json"

  Scenario: Same expected file works with a different user ID
    # The beauty of parameterized matchers: the same expected JSON file works
    # regardless of which user ID is used — the matcher resolves it dynamically
    # from TestContext at runtime.
    When I create a book with title "Refactoring" by author "Martin Fowler" as user "senior-dev-user-99"
    Then the response status should be 201
    And the response should match the Phase 6 expected file "expected/phase6/create-book-response.json"
    # ↑ Exact same expected file, different user ID → both pass.
    #   In BOOST, this is how the same expected JSON file is reused across
    #   environments where the SERVICE_STUDY_ADMIN has different UUIDs.

