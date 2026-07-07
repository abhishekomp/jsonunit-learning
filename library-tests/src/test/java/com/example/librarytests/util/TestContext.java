package com.example.librarytests.util;

import java.util.HashMap;
import java.util.Map;

/**
 * Thread-local key/value store used across step definitions and custom matchers.
 *
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │  WHY THIS EXISTS — The Phase 6 (Parameterized Matcher) Problem              │
 * ├─────────────────────────────────────────────────────────────────────────────┤
 * │  When a test calls  POST /api/books  with  X-User-Id: api-tester-42         │
 * │  the API echoes that value back as  "createdBy": "api-tester-42"            │
 * │                                                                             │
 * │  The test knows WHAT it sent (it's the tester's choice), but the expected  │
 * │  JSON template on disk cannot be hard-coded with "api-tester-42" because   │
 * │  the user ID varies per environment / run.                                  │
 * │                                                                             │
 * │  Solution (mirrors BOOST's dynamicValueMatcher):                            │
 * │   1. Before the API call:  TestContext.set("CREATED_BY_USER", userId)       │
 * │   2. In the expected JSON: "${json-unit.matches:contextValueMatcher}        │
 * │                              CREATED_BY_USER"                               │
 * │   3. ContextValueMatcher.setParameter("CREATED_BY_USER") reads the value   │
 * │      back and compares it with the actual JSON field.                       │
 * └─────────────────────────────────────────────────────────────────────────────┘
 *
 * BOOST equivalent:  CucumberDynamicValueExtractService + DynamicValueMatcher
 */
public class TestContext {

    private static final ThreadLocal<Map<String, String>> STORE =
            ThreadLocal.withInitial(HashMap::new);

    /** Store a named value (call this BEFORE making the API request). */
    public static void set(String key, String value) {
        STORE.get().put(key, value);
    }

    /** Retrieve a previously stored value (called by ContextValueMatcher). */
    public static String get(String key) {
        return STORE.get().get(key);
    }

    /** Clear all values — called in @Before hooks before each scenario. */
    public static void clear() {
        STORE.get().clear();
    }
}

