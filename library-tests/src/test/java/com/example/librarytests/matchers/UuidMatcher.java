package com.example.librarytests.matchers;

import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;

import java.util.regex.Pattern;

/**
 * ══════════════════════════════════════════════════════════════════════════════
 * PHASE 5 CUSTOM MATCHER — UuidMatcher
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * A Hamcrest matcher that checks whether a value is a valid UUID string.
 *
 * Usage in expected JSON:
 *   "${json-unit.matches:isValidUuid}"
 *
 * Registration (in step definition):
 *   assertThatJson(response)
 *       .withMatcher("isValidUuid", new UuidMatcher())
 *       .isEqualTo(expectedJson);
 *
 * BOOST equivalent:
 *   com.az.ip.dmdp.commons.test.approvals.jsonapprovals.matcher.UuidMatcher
 *   Used as "${json-unit.matches:isUUID}"
 */
public class UuidMatcher extends BaseMatcher<Object> {

    private static final Pattern UUID_PATTERN = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean matches(Object actual) {
        if (!(actual instanceof String s)) return false;
        return UUID_PATTERN.matcher(s).matches();
    }

    @Override
    public void describeTo(Description description) {
        description.appendText("a valid UUID string (xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx)");
    }

    @Override
    public void describeMismatch(Object item, Description description) {
        description.appendText("was ").appendValue(item).appendText(" which is not a valid UUID");
    }
}

