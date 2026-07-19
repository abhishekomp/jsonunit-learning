package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import com.example.librarytests.matchers.ContextValueMatcher;
import com.example.librarytests.matchers.RecentTimestampMatcher;
import com.example.librarytests.matchers.UuidMatcher;
import com.example.librarytests.util.ResourceLoader;
import io.cucumber.java.en.Then;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.core.Option.TREATING_NULL_AS_ABSENT;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 6 — Parameterized Custom Matchers  (ParametrizedMatcher)
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * This is the most powerful JSONUnit pattern and the one used most heavily in
 * the BOOST system-test suite.
 *
 * CONCEPT:
 *   A "parameterized matcher" is a custom matcher that receives a PARAMETER from
 *   the expected JSON string at assertion time.  The parameter is the text that
 *   follows the matcher name in the placeholder:
 *
 *     "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
 *                                              ^^^^^^^^^^^^^^^^
 *                                              this is the parameter
 *
 *   JSONUnit calls setParameter("CREATED_BY_USER") on the matcher, then calls
 *   matches(actualValue).
 *
 * WHY IS THIS USEFUL?
 *   The "createdBy" field in the API response contains the user ID that was
 *   passed as the X-User-Id request header.  We don't want to hard-code the
 *   user ID in the expected JSON file because it can differ per environment.
 *
 *   Instead:
 *     Step 1 (CommonSteps):  TestContext.set("CREATED_BY_USER", "api-tester-42")
 *     Step 2 (expected JSON): "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
 *     Step 3 (this class):   .withMatcher("contextValueMatcher", new ContextValueMatcher())
 *
 *   ContextValueMatcher.setParameter("CREATED_BY_USER") looks up "api-tester-42"
 *   from TestContext and compares it to the actual "createdBy" in the response.
 *
 * ══════════════════════════════════════════════════════════════════════════════
 * BOOST EXACT EQUIVALENT:
 *
 *   BOOST expected JSON (D169DC00111_SUBJECTS.json line 52):
 *     "createdBy": "${json-unit.matches:dynamicValueMatcher}USER_ID:SERVICE_STUDY_ADMIN"
 *
 *   BOOST registration (JsonDynamicValuesAssertionService.java line 81):
 *     .withMatcher(dynamicValueMatcher.getMatcherName(), dynamicValueMatcher)
 *
 *   BOOST resolution (DynamicValueMatcher.setParameter):
 *     parameter = "USER_ID:SERVICE_STUDY_ADMIN"
 *     → extractValueFromSingleDynamicValueExpression("USER_ID:SERVICE_STUDY_ADMIN")
 *     → looks up the registered user id of SERVICE_STUDY_ADMIN from session context
 *     → expectedValue = "some-uuid-from-authentication"
 *
 *   Our learning version:
 *     parameter = "CREATED_BY_USER"
 *     → TestContext.get("CREATED_BY_USER")
 *     → expectedValue = "api-tester-42"  (stored by step definition before the request)
 * ══════════════════════════════════════════════════════════════════════════════
 */
public class Phase6ParametrizedMatchersSteps {

    private final ScenarioState state;

    public Phase6ParametrizedMatchersSteps(ScenarioState state) {
        this.state = state;
    }

    /**
     * Loads the expected JSON from file and registers ALL custom matchers —
     * both the simple ones from Phase 5 and the parameterized ContextValueMatcher.
     *
     * The expected file at expected/phase6/create-book-response.json contains:
     *   "id":        "${json-unit.matches:isValidUuid}"
     *   "createdAt": "${json-unit.matches:isRecentTimestamp}"
     *   "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"   ← new!
     */
    @Then("the response should match the Phase 6 expected file {string}")
    public void matchUsingParametrizedMatcher(String expectedFilePath) {
        String expectedJson = ResourceLoader.load(expectedFilePath);

        assertThatJson(state.lastResponseBody)
                .when(TREATING_NULL_AS_ABSENT)
                .withMatcher("isValidUuid",         new UuidMatcher())
                .withMatcher("isRecentTimestamp",   new RecentTimestampMatcher())
                .withMatcher("contextValueMatcher", new ContextValueMatcher()) // ← parameterized!
                .isEqualTo(expectedJson);
    }

    /**
     * Demonstrates that a SINGLE registered ContextValueMatcher instance handles
     * MULTIPLE context keys within the same expected JSON.
     *
     * The expected file at expected/phase6/create-book-response-multi-key.json uses
     * contextValueMatcher TWICE with DIFFERENT parameters:
     *   "title":     "${json-unit.matches:contextValueMatcher}EXPECTED_TITLE"
     *   "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
     *
     * JSONUnit processes each placeholder in sequence:
     *   1. setParameter("EXPECTED_TITLE")  → expectedValue = TestContext.get("EXPECTED_TITLE")
     *      matches(actualTitle)            → true ✓
     *   2. setParameter("CREATED_BY_USER") → expectedValue = TestContext.get("CREATED_BY_USER")
     *      matches(actualCreatedBy)        → true ✓
     *
     * The ONE registered instance is reused — setParameter() resets its state for each
     * placeholder.  CommonSteps.createBookAsUser() stores BOTH keys in TestContext before
     * the request, so both lookups succeed.
     *
     * BOOST parallel: multiple "${json-unit.matches:dynamicValueMatcher}KEY" placeholders
     * in the same expected JSON file all resolve through the single registered instance.
     */
    @Then("the response should match the Phase 6 multi-key expected file {string}")
    public void matchUsingMultipleParametrizedKeys(String expectedFilePath) {
        String expectedJson = ResourceLoader.load(expectedFilePath);

        // One ContextValueMatcher instance handles BOTH "EXPECTED_TITLE" and "CREATED_BY_USER"
        // because JSONUnit calls setParameter() before each matches() call.
        assertThatJson(state.lastResponseBody)
                .when(TREATING_NULL_AS_ABSENT)
                .withMatcher("isValidUuid",         new UuidMatcher())
                .withMatcher("isRecentTimestamp",   new RecentTimestampMatcher())
                .withMatcher("contextValueMatcher", new ContextValueMatcher()) // handles both keys!
                .isEqualTo(expectedJson);
    }
}

