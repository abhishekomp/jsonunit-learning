package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import io.cucumber.java.en.Then;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 1 — Basic JSON Assertion
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * What you learn here:
 *   • assertThatJson(actual).isEqualTo(expected)  is the core JSONUnit entry point
 *   • JSONUnit parses both sides as JSON before comparing — order of keys does
 *     NOT matter (unlike plain string comparison)
 *   • On mismatch it reports the exact JSON path of the difference, e.g.:
 *       "Different value found in node "title", expected: <"Nineteen Eighty-Four">
 *        but was: <"1984">."
 *   • Works perfectly for STATIC data (pre-seeded books with fixed UUIDs/timestamps)
 *
 * Limitation discovered in Phase 1:
 *   If any field is DYNAMIC (e.g. a new UUID generated at runtime, or createdAt = now()),
 *   exact matching becomes impossible → see Phase 2 for the solution.
 */
public class Phase1ExactMatchingSteps {

    private final ScenarioState state;

    public Phase1ExactMatchingSteps(ScenarioState state) {
        this.state = state;
    }

    @Then("the response status should be {int}")
    public void verifyResponseStatus(int expectedStatus) {
        assertThat(state.lastStatusCode)
                .as("HTTP response status")
                .isEqualTo(expectedStatus);
    }

    /**
     * Core Phase 1 step.
     *
     * The expected JSON comes from the feature-file docstring (triple-quoted text
     * block under the step).  JSONUnit parses both strings and compares them as
     * JSON trees — field ordering and whitespace are ignored automatically.
     *
     * assertThatJson() returns a ConfigurableJsonAssert — the fluent builder
     * you add options and matchers to in later phases.
     */
    @Then("the response should exactly match:")
    public void exactMatch(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                .isEqualTo(expectedJson);
        // ↑  That's all.  This is the simplest possible JSONUnit assertion.
        //    JSONUnit will tell you EXACTLY which field differs and by how much.
    }

    /**
     * Single-field assertion using JSONUnit's inPath() — demonstrates navigating
     * into nested JSON to assert one field at a time.
     */
    @Then("the JSON field {string} should be {string}")
    public void fieldShouldBeString(String jsonPath, String expected) {
        assertThatJson(state.lastResponseBody)
                .inPath("$." + jsonPath)  // e.g. "$.title" or "$.author.name"
                .isEqualTo("\"" + expected + "\"");
    }

    @Then("the JSON field {string} should be {double}")
    public void fieldShouldBeNumber(String jsonPath, Double expected) {
        assertThatJson(state.lastResponseBody)
                .inPath("$." + jsonPath)
                .isEqualTo(expected);
    }
}

