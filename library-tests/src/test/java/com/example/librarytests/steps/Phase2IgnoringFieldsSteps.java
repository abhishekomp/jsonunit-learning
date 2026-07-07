package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import io.cucumber.java.en.Then;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 2 — Ignoring Dynamic Fields
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * PROBLEM (from Phase 1):
 *   POST /api/books generates a random UUID as "id" and Instant.now() as
 *   "createdAt" and "updatedAt".  You cannot write the exact expected values in
 *   advance, so exact matching fails.
 *
 * SOLUTION — JSONUnit special placeholders:
 *
 *   "${json-unit.ignore}"
 *     Replaces the VALUE of a field in the expected JSON.
 *     JSONUnit checks that the field EXISTS but does not check its value.
 *     The key is still required to be present in the actual JSON.
 *
 *   "${json-unit.ignore-element}"
 *     Replaces the entire KEY + VALUE in the expected JSON.
 *     The field need not exist in the actual JSON at all.
 *     (Useful when the field might be absent in some responses.)
 *
 * Examples:
 *   "id":        "${json-unit.ignore}"          → id must exist, any value OK
 *   "createdAt": "${json-unit.ignore}"          → createdAt must exist, any value OK
 *   "isbn":      "${json-unit.ignore-element}"  → isbn may or may not exist, either way passes
 *
 * BOOST usage:
 *   Many BOOST expected JSON files use ${json-unit.ignore} for fields like
 *   "eventId", "paging.prev", "paging.next" — see D169DC00111_SUBJECTS.json.
 */
public class Phase2IgnoringFieldsSteps {

    private final ScenarioState state;

    public Phase2IgnoringFieldsSteps(ScenarioState state) {
        this.state = state;
    }

    /**
     * Demonstrates ${json-unit.ignore} — field must exist, value is not checked.
     *
     * The expected docstring in the feature file will look like:
     *   {
     *     "id":        "${json-unit.ignore}",
     *     "title":     "Effective Java",
     *     "createdAt": "${json-unit.ignore}",
     *     ...
     *   }
     */
    @Then("the response should match ignoring dynamic fields:")
    public void matchIgnoringDynamicFields(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                // No special configuration needed!
                // ${json-unit.ignore} and ${json-unit.ignore-element} are
                // built-in placeholders recognised by JSONUnit automatically.
                .isEqualTo(expectedJson);
    }
}

