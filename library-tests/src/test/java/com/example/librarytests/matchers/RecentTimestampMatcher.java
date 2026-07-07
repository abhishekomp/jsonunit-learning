package com.example.librarytests.matchers;

import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 5 CUSTOM MATCHER — RecentTimestampMatcher
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * Checks that a timestamp string is "recent" — i.e., it was generated within
 * the last 5 minutes and is not in the future.  This handles the case where a
 * POST /api/books sets createdAt = Instant.now() and we need to validate it
 * without knowing the exact value ahead of time.
 *
 * Usage in expected JSON:
 *   "${json-unit.matches:isRecentTimestamp}"
 *
 * Registration (in step definition):
 *   assertThatJson(response)
 *       .withMatcher("isRecentTimestamp", new RecentTimestampMatcher())
 *       .isEqualTo(expectedJson);
 *
 * BOOST equivalent:
 *   TimestampRunningPeriodMatcher — checks that a timestamp falls between the
 *   test-session start time and now.
 *   Used as "${json-unit.matches:timestampRunningPeriodMatcher}"
 */
public class RecentTimestampMatcher extends BaseMatcher<Object> {

    /**
     * Accepts timestamps generated up to 5 minutes before the assertion runs.
     * This window is generous enough to survive slow CI pipelines.
     */
    private static final int WINDOW_MINUTES = 5;

    @Override
    public boolean matches(Object actual) {
        if (!(actual instanceof String s)) return false;

        try {
            Instant timestamp    = Instant.parse(s);
            Instant lowerBound   = Instant.now().minus(WINDOW_MINUTES, ChronoUnit.MINUTES);
            Instant upperBound   = Instant.now().plusSeconds(10); // small grace for clock skew

            return timestamp.isAfter(lowerBound) && timestamp.isBefore(upperBound);
        } catch (DateTimeParseException e) {
            return false; // value is not a parseable ISO-8601 timestamp
        }
    }

    @Override
    public void describeTo(Description description) {
        description.appendText(
                "a recent ISO-8601 timestamp (within the last " + WINDOW_MINUTES + " minutes)");
    }

    @Override
    public void describeMismatch(Object item, Description description) {
        description.appendText("was ").appendValue(item)
                .appendText(" which is either not an ISO-8601 timestamp or is older than ")
                .appendText(WINDOW_MINUTES + " minutes");
    }
}

