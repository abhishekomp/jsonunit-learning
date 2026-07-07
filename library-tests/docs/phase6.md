# Phase 6 — Parameterized Custom Matchers

## What You Learn

> Implement `ParametrizedMatcher` to receive a runtime parameter from the
> expected JSON string. The parameter is used to look up the expected value
> from a context store — the exact pattern BOOST uses with `dynamicValueMatcher`.

---

## The Problem

The `createdBy` field is set by the API to whatever we send in `X-User-Id`.
The test *chooses* which user ID to send, but the expected JSON **file on disk**
cannot be hard-coded because:
- In environment A, the service account user ID is `"svc-user-abc"`
- In environment B, it's `"svc-user-xyz"`
- In a unit test it might be `"api-tester-42"`

A simple custom matcher like `UuidMatcher` (Phase 5) doesn't solve this because
it has no way of knowing what the test just sent.

---

## The Solution: `ParametrizedMatcher`

```java
interface ParametrizedMatcher {
    void setParameter(String parameter);
}
```

JSONUnit calls `setParameter()` with whatever text follows the matcher name
in the expected JSON:

```
"${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
                                         ^^^^^^^^^^^^^^^^
                                         JSONUnit calls setParameter("CREATED_BY_USER")
```

Then `matches(actualValue)` is called as usual.

---

## How `ContextValueMatcher` Works

**File:** `src/test/java/.../matchers/ContextValueMatcher.java`

```java
public class ContextValueMatcher extends BaseMatcher<Object>
        implements ParametrizedMatcher {    // ← implement this interface

    private String expectedValue;

    @Override
    public void setParameter(String parameter) {
        // parameter = "CREATED_BY_USER"
        this.expectedValue = TestContext.get(parameter);   // ← look up from context store
        // at this point, expectedValue = "api-tester-42" (stored by step def before request)
    }

    @Override
    public boolean matches(Object actual) {
        return expectedValue != null && expectedValue.equals(actual);
    }
}
```

---

## The Complete Flow

```
┌─────────────────────────────────────────────────────────────────────────┐
│ STEP 1: Feature file step                                               │
│                                                                         │
│   When I create a book ... as user "api-tester-42"                      │
└───────────────────────────────┬─────────────────────────────────────────┘
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│ STEP 2: CommonSteps.createBookAsUser()                                  │
│                                                                         │
│   TestContext.set("CREATED_BY_USER", "api-tester-42")  ← store FIRST   │
│   POST /api/books  with  X-User-Id: api-tester-42                       │
└───────────────────────────────┬─────────────────────────────────────────┘
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│ STEP 3: API response                                                    │
│                                                                         │
│   { "createdBy": "api-tester-42", "id": "some-uuid", ... }             │
└───────────────────────────────┬─────────────────────────────────────────┘
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│ STEP 4: Assertion step                                                  │
│                                                                         │
│   Phase6Steps loads expected/phase6/create-book-response.json:          │
│   { "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER" } │
│                                                                         │
│   assertThatJson(response)                                              │
│       .withMatcher("contextValueMatcher", new ContextValueMatcher())   │
│       .isEqualTo(expectedJson)                                          │
└───────────────────────────────┬─────────────────────────────────────────┘
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│ STEP 5: JSONUnit processes the placeholder                              │
│                                                                         │
│   contextValueMatcher.setParameter("CREATED_BY_USER")                  │
│   → expectedValue = TestContext.get("CREATED_BY_USER")                  │
│   → expectedValue = "api-tester-42"                                    │
│                                                                         │
│   contextValueMatcher.matches("api-tester-42")  →  true  ✓             │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## The Expected JSON File

**File:** `src/test/resources/expected/phase6/create-book-response.json`

```json
{
  "id":        "${json-unit.matches:isValidUuid}",
  "title":     "${json-unit.any-string}",
  "author": {
    "id":   "${json-unit.matches:isValidUuid}",
    "name": "${json-unit.any-string}"
  },
  "genres":      ["Fiction", "Adventure"],
  "publishedAt": "2023-06-01T00:00:00Z",
  "createdAt":   "${json-unit.matches:isRecentTimestamp}",
  "updatedAt":   "${json-unit.matches:isRecentTimestamp}",
  "createdBy":   "${json-unit.matches:contextValueMatcher}CREATED_BY_USER",
  "rating":      4.5,
  "available":   true,
  "isbn":        null
}
```

This **same file** works regardless of which user ID is sent.
The `contextValueMatcher` resolves it at runtime.

---

## The BOOST Exact Equivalent

```
This project                          BOOST project
────────────────────────────────────  ──────────────────────────────────────────
ContextValueMatcher                   DynamicValueMatcher
TestContext                           CucumberDynamicValueExtractService
TestContext.set("CREATED_BY_USER",    (stores user UUID after authentication)
    "api-tester-42")

Expected JSON:                        Expected JSON (D169DC00111_SUBJECTS.json):
"${json-unit.matches:                 "${json-unit.matches:
  contextValueMatcher}                  dynamicValueMatcher}
  CREATED_BY_USER"                      USER_ID:SERVICE_STUDY_ADMIN"

setParameter("CREATED_BY_USER")       setParameter("USER_ID:SERVICE_STUDY_ADMIN")
→ TestContext.get("CREATED_BY_USER")  → extractValueFromSingleDynamicValueExpression(
→ "api-tester-42"                         "USER_ID:SERVICE_STUDY_ADMIN")
                                      → UUID of SERVICE_STUDY_ADMIN user
```

The BOOST parameter format `USER_ID:SERVICE_STUDY_ADMIN` is more sophisticated
(colon-separated type:name expression) but the fundamental mechanism is identical:
the parameter is a KEY that resolves to the expected value from a context store.

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase6-parameterized-matchers.feature` | Two scenarios using the same file with different user IDs |
| `src/test/java/.../steps/Phase6ParametrizedMatchersSteps.java` | `.withMatcher("contextValueMatcher", new ContextValueMatcher())` |
| `src/test/java/.../matchers/ContextValueMatcher.java` | `implements ParametrizedMatcher`, `setParameter()`, `TestContext.get()` |
| `src/test/java/.../steps/CommonSteps.java` | `createBookAsUser()` — `TestContext.set()` is called BEFORE the request |
| `src/test/java/.../util/TestContext.java` | The thread-local key/value store |
| `src/test/resources/expected/phase6/create-book-response.json` | The expected JSON using `contextValueMatcher` |

---

## Run This Phase

```bash
mvn test -Dcucumber.filter.tags="@phase6"
```

Expected: 2 scenarios passing (same file, two different user IDs — both pass).

---

## Run All Phases

```bash
mvn test
```

Expected: **14 scenarios, all passing.**

---

## Summary: All 6 JSONUnit Techniques

| Phase | Technique | How to Use |
|---|---|---|
| 1 | Exact comparison | `assertThatJson(a).isEqualTo(e)` |
| 2 | Ignore placeholders | `"${json-unit.ignore}"`, `"${json-unit.ignore-element}"` |
| 3 | Options | `.when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER, ...)` |
| 4 | Built-in matchers | `"${json-unit.any-string}"`, `"${json-unit.regex}[...]"` |
| 5 | Custom matcher | `extends BaseMatcher` + `.withMatcher("name", new MyMatcher())` |
| 6 | Parameterized matcher | `implements ParametrizedMatcher` + `setParameter()` + context store |

