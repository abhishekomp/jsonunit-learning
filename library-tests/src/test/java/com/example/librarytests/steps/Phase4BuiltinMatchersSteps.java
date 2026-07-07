package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import io.cucumber.java.en.Then;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 4 — Built-in Type Matchers / Placeholder Patterns
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * JSONUnit ships with several built-in placeholder patterns you can embed
 * directly in the expected JSON string without registering anything.
 *
 * ┌────────────────────────────────────┬────────────────────────────────────────┐
 * │ Placeholder                        │ Matches                                │
 * ├────────────────────────────────────┼────────────────────────────────────────┤
 * │ ${json-unit.any-string}            │ Any non-null string value              │
 * │ ${json-unit.any-number}            │ Any numeric value (int, long, double…) │
 * │ ${json-unit.any-boolean}           │ true or false                          │
 * │ ${json-unit.ignore}                │ Any value (seen in Phase 2)            │
 * │ ${json-unit.ignore-element}        │ Field absent or any value              │
 * │ ${json-unit.regex}[pattern]        │ Value matches the given regex          │
 * └────────────────────────────────────┴────────────────────────────────────────┘
 *
 * When to use these vs. custom matchers (Phase 5):
 *   • Built-in placeholders  →  quick checks ("is it a string?", "is it a number?")
 *   • Custom matchers        →  domain-specific logic ("is it a valid UUID?",
 *                               "was this timestamp generated in the last 5 min?")
 *
 * These require NO registration — they are always available.
 */
public class Phase4BuiltinMatchersSteps {

    private final ScenarioState state;

    public Phase4BuiltinMatchersSteps(ScenarioState state) {
        this.state = state;
    }

    /**
     * Uses ${json-unit.any-string}, ${json-unit.any-number}, ${json-unit.any-boolean},
     * and ${json-unit.regex} in the expected JSON docstring.
     *
     * No special configuration — these placeholders are recognised automatically.
     */
    @Then("the response should match using built-in type matchers:")
    public void matchUsingBuiltinMatchers(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                // No .withMatcher() calls needed — built-in patterns work out of the box
                .isEqualTo(expectedJson);
    }
}

