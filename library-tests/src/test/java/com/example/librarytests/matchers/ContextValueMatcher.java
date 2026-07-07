package com.example.librarytests.matchers;

import com.example.librarytests.util.TestContext;
import net.javacrumbs.jsonunit.core.ParametrizedMatcher;
import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 6 PARAMETERIZED MATCHER — ContextValueMatcher
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * This is the most advanced JSONUnit feature and the closest mirror to what
 * the BOOST project does with its DynamicValueMatcher.
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │  HOW PARAMETERIZED MATCHERS WORK                                            │
 * ├─────────────────────────────────────────────────────────────────────────────┤
 * │  Regular matcher:  "${json-unit.matches:myMatcher}"                         │
 * │      → JSONUnit calls  myMatcher.matches(actualValue)                       │
 * │                                                                             │
 * │  Parameterized:   "${json-unit.matches:myMatcher}SOME_PARAMETER"            │
 * │      → JSONUnit calls  myMatcher.setParameter("SOME_PARAMETER")  FIRST      │
 * │      → then calls      myMatcher.matches(actualValue)                       │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * ContextValueMatcher uses the PARAMETER as a lookup key in TestContext.
 * The test sets the expected value there BEFORE the assertion runs.
 *
 * Full flow:
 *   1. Feature file step:
 *        When I create a book ... as user "api-tester-42"
 *   2. Step definition stores:
 *        TestContext.set("CREATED_BY_USER", "api-tester-42")
 *   3. Expected JSON (in file):
 *        "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
 *   4. At assertion time:
 *        setParameter("CREATED_BY_USER")  →  expectedValue = "api-tester-42"
 *        matches("api-tester-42")         →  true  ✓
 *
 * ══════════════════════════════════════════════════════════════════════════════
 * BOOST EQUIVALENT:
 *   DynamicValueMatcher + CucumberDynamicValueExtractService
 *   Used as:  "${json-unit.matches:dynamicValueMatcher}USER_ID:SERVICE_STUDY_ADMIN"
 *   Where:    USER_ID:SERVICE_STUDY_ADMIN is a "dynamic value expression" that the
 *             CucumberDynamicValueExtractService resolves by looking up the actual
 *             user-id of the SERVICE_STUDY_ADMIN role from its context store.
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * To use this matcher:
 *   assertThatJson(response)
 *       .withMatcher("contextValueMatcher", new ContextValueMatcher())
 *       .isEqualTo(expectedJson);
 */
public class ContextValueMatcher extends BaseMatcher<Object> implements ParametrizedMatcher {

    /** Resolved by setParameter() before matches() is called. */
    private String expectedValue;

    /**
     * Called by JSONUnit with the text that comes AFTER the matcher name in
     * the expected JSON, e.g. "CREATED_BY_USER".
     *
     * We use this parameter as a key to look up the real expected value from
     * TestContext (where the step definition stored it earlier).
     */
    @Override
    public void setParameter(String parameter) {
        this.expectedValue = TestContext.get(parameter);

        if (this.expectedValue == null) {
            throw new IllegalStateException(
                    "ContextValueMatcher: no value stored in TestContext for key '"
                    + parameter + "'. Did you call TestContext.set(\"" + parameter
                    + "\", ...) before making the API request?");
        }
    }

    @Override
    public boolean matches(Object actual) {
        return expectedValue != null && expectedValue.equals(actual);
    }

    @Override
    public void describeTo(Description description) {
        description.appendText("context value: ").appendValue(expectedValue);
    }

    @Override
    public void describeMismatch(Object item, Description description) {
        description.appendText("was ").appendValue(item)
                .appendText(" but expected context value ").appendValue(expectedValue);
    }
}

