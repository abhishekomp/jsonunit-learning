package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import com.example.librarytests.matchers.RecentTimestampMatcher;
import com.example.librarytests.matchers.UuidMatcher;
import com.example.librarytests.util.ResourceLoader;
import io.cucumber.java.en.Then;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.core.Option.TREATING_NULL_AS_ABSENT;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 5 — Custom Hamcrest Matchers
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * When built-in placeholders (Phase 4) are not enough, you can write your own
 * Hamcrest matchers and register them with JSONUnit.
 *
 * RECIPE:
 *   1. Create a class that extends BaseMatcher<T>
 *   2. Override matches(Object actual) with your logic
 *   3. Register it:  .withMatcher("myMatcherName", new MyMatcher())
 *   4. Use it in expected JSON:  "${json-unit.matches:myMatcherName}"
 *
 * This phase registers two custom matchers:
 *   • UuidMatcher        → "${json-unit.matches:isValidUuid}"
 *     Checks that the value is a properly formatted UUID string.
 *
 *   • RecentTimestampMatcher → "${json-unit.matches:isRecentTimestamp}"
 *     Checks that the value is an ISO-8601 timestamp generated within the last
 *     5 minutes (handles the dynamic createdAt / updatedAt fields from POST).
 *
 * The expected JSON is loaded from a FILE (not a docstring) — this mirrors the
 * BOOST project where expected JSON files live under src/test/resources/.../expected/
 *
 * BOOST equivalents:
 *   UuidMatcher          → com.az.ip.dmdp.commons.test.approvals.jsonapprovals.matcher.UuidMatcher
 *   RecentTimestamp…     → TimestampRunningPeriodMatcher
 *   Registration site    → JsonDynamicValuesAssertionService.generateJsonAssertConfigFromActualRepsonse()
 */
public class Phase5CustomMatchersSteps {

    private final ScenarioState state;

    public Phase5CustomMatchersSteps(ScenarioState state) {
        this.state = state;
    }

    /**
     * Loads the expected JSON from a classpath file (mirrors BOOST's file-based approach)
     * and asserts with two custom matchers registered.
     *
     * The expected file at expected/phase5/create-book-response.json contains:
     *   "id":        "${json-unit.matches:isValidUuid}"
     *   "createdAt": "${json-unit.matches:isRecentTimestamp}"
     *   "updatedAt": "${json-unit.matches:isRecentTimestamp}"
     */
    @Then("the response should match the Phase 5 expected file {string}")
    public void matchUsingCustomMatchers(String expectedFilePath) {
        String expectedJson = ResourceLoader.load(expectedFilePath);

        assertThatJson(state.lastResponseBody)
                .when(TREATING_NULL_AS_ABSENT)
                .withMatcher("isValidUuid",        new UuidMatcher())          // ← register
                .withMatcher("isRecentTimestamp",  new RecentTimestampMatcher()) // ← register
                .isEqualTo(expectedJson);
    }
}

