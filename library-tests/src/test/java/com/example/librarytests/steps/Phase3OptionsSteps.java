package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import io.cucumber.java.en.Then;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static net.javacrumbs.jsonunit.core.Option.TREATING_NULL_AS_ABSENT;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 3 — JSONUnit Options
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * JSONUnit Options are configured via .when(Option.XYZ) on the assertion builder.
 * They control HOW the comparison is performed.
 *
 * ┌──────────────────────────────────┬──────────────────────────────────────────┐
 * │ Option                           │ Effect                                   │
 * ├──────────────────────────────────┼──────────────────────────────────────────┤
 * │ IGNORING_ARRAY_ORDER             │ Arrays are compared as sets — element    │
 * │                                  │ order does not matter.                   │
 * │                                  │ API: ["C","A","B"] == expected: ["A","B","C"] │
 * ├──────────────────────────────────┼──────────────────────────────────────────┤
 * │ TREATING_NULL_AS_ABSENT          │ A null value in actual is treated the    │
 * │                                  │ same as the field being completely absent│
 * │                                  │ from the expected JSON.                  │
 * │                                  │ Actual: {"isbn": null}                   │
 * │                                  │ Expected (no isbn key) → PASSES          │
 * ├──────────────────────────────────┼──────────────────────────────────────────┤
 * │ IGNORING_EXTRA_FIELDS            │ The actual JSON may have more fields     │
 * │                                  │ than the expected JSON.  Extra fields in │
 * │                                  │ actual are silently ignored.             │
 * │                                  │ Useful for "only check these 2 fields"   │
 * └──────────────────────────────────┴──────────────────────────────────────────┘
 *
 * BOOST usage:
 *   JsonDynamicValuesAssertionService uses TREATING_NULL_AS_ABSENT and
 *   IGNORING_ARRAY_ORDER for ALL assertions — see generateJsonAssertConfigFromActualRepsonse().
 */
public class Phase3OptionsSteps {

    private final ScenarioState state;

    public Phase3OptionsSteps(ScenarioState state) {
        this.state = state;
    }

    /**
     * IGNORING_ARRAY_ORDER:
     * The API may return genres in any order depending on internal storage.
     * This option makes the comparison order-independent.
     */
    @Then("the response should match ignoring array order:")
    public void matchIgnoringArrayOrder(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                .when(IGNORING_ARRAY_ORDER)   // ← the key option
                .isEqualTo(expectedJson);
    }

    /**
     * TREATING_NULL_AS_ABSENT:
     * Book 3 (To Kill a Mockingbird) has isbn = null.
     * The expected JSON does NOT include the "isbn" key at all.
     * Without this option, JSONUnit would fail with "Extra key in actual: isbn".
     * With it, null == absent → passes.
     */
    @Then("the response should match treating null as absent:")
    public void matchTreatingNullAsAbsent(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                .when(TREATING_NULL_AS_ABSENT)  // ← the key option
                .isEqualTo(expectedJson);
    }

    /**
     * IGNORING_EXTRA_FIELDS:
     * The expected JSON only lists "title" and "author.name".
     * The actual response has 10+ fields.
     * This option allows you to write a PARTIAL expected JSON — only the fields
     * you care about.
     */
    @Then("the response should match ignoring extra fields:")
    public void matchIgnoringExtraFields(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                .when(IGNORING_EXTRA_FIELDS)   // ← the key option
                .isEqualTo(expectedJson);
    }

    /**
     * Combining multiple options — shows real-world assertion style
     * (similar to how BOOST uses both TREATING_NULL_AS_ABSENT and IGNORING_ARRAY_ORDER).
     */
    @Then("the response should match with combined options:")
    public void matchWithCombinedOptions(String expectedJson) {
        assertThatJson(state.lastResponseBody)
                .when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER, IGNORING_EXTRA_FIELDS)
                .isEqualTo(expectedJson);
    }
}

