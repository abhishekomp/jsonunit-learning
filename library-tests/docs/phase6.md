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

## Lifecycle: Exact Method Call Order

Understanding the precise sequence prevents common bugs:

```
assertThatJson(responseBody)
    .withMatcher("contextValueMatcher", new ContextValueMatcher())  // ← registers instance
    .isEqualTo(expectedJson);                                        // ← triggers ALL of the below
```

When `isEqualTo()` executes, for EACH `${json-unit.matches:contextValueMatcher}PARAM`
placeholder found in the expected JSON, JSONUnit does **in strict sequence**:

```
1.  contextValueMatcher.setParameter("PARAM")   // ← sets expectedValue from TestContext
2.  contextValueMatcher.matches(actualValue)    // ← compares actualValue to expectedValue
    ↑ if false → calls describeTo() + describeMismatch() for the error message, then fails
```

**Critical rule:** `setParameter()` is ALWAYS called immediately before the paired
`matches()` call.  The same instance is reused for every placeholder with that matcher
name (see "Multiple Context Keys" below).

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

## Multiple Context Keys — Same Matcher, Different Parameters

A single registered `ContextValueMatcher` instance can serve **multiple** placeholders
in the same JSON, each with a different parameter key.

**File:** `src/test/resources/expected/phase6/create-book-response-multi-key.json`

```json
{
  "title":     "${json-unit.matches:contextValueMatcher}EXPECTED_TITLE",
  ...
  "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
}
```

JSONUnit processes both placeholders **sequentially** against the **same instance**:

```
setParameter("EXPECTED_TITLE")   → expectedValue = TestContext.get("EXPECTED_TITLE")  = "Clean Code"
matches("Clean Code")            → true ✓

setParameter("CREATED_BY_USER")  → expectedValue = TestContext.get("CREATED_BY_USER") = "tech-lead-99"
matches("tech-lead-99")          → true ✓
```

Because `setParameter()` is called before each `matches()`, the instance is correctly
"re-parameterised" for every placeholder it encounters — **no need to register two
separate instances**.

**In code:**
```java
assertThatJson(state.lastResponseBody)
    .withMatcher("contextValueMatcher", new ContextValueMatcher()) // one instance, two keys
    .isEqualTo(expectedJson);
```

**CommonSteps stores both keys before the request:**
```java
TestContext.set("CREATED_BY_USER", userId);
TestContext.set("EXPECTED_TITLE",  title);
```

**BOOST parallel:** a single `dynamicValueMatcher` registration in
`JsonDynamicValuesAssertionService` handles every `${json-unit.matches:dynamicValueMatcher}KEY`
placeholder in the JSON — whether there are 2 or 20 of them.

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

## Hamcrest Contract: Good Error Messages

`ContextValueMatcher` extends `BaseMatcher<Object>` which requires two methods
beyond `matches()`:

```java
@Override
public void describeTo(Description description) {
    // Describes what was EXPECTED — used in "Expected: …" line of the error
    description.appendText("context value: ").appendValue(expectedValue);
}

@Override
public void describeMismatch(Object item, Description description) {
    // Describes what was ACTUAL — used in "but: …" line of the error
    description.appendText("was ").appendValue(item)
               .appendText(" but expected context value ").appendValue(expectedValue);
}
```

These methods are only called when `matches()` returns `false`.  Implementing them
turns a cryptic failure into a readable one.  **Always implement both** in your custom
matchers — see "What a Failure Looks Like" below.

---

## What a Failure Looks Like

### Scenario: wrong user ID stored in context

```
TestContext.set("CREATED_BY_USER", "wrong-user");
// API responds with "createdBy": "api-tester-42"
```

JSONUnit failure message (shaped by `describeTo` / `describeMismatch`):

```
JSON documents are different!
Different value found in node "createdBy", expected:
<context value: "wrong-user"> but was:
<was "api-tester-42" but expected context value "wrong-user">
```

### Scenario: context key never set (`TestContext.set()` not called)

`ContextValueMatcher.setParameter()` throws immediately with a clear message:

```
IllegalStateException: ContextValueMatcher: no value stored in TestContext for key
'CREATED_BY_USER'. Did you call TestContext.set("CREATED_BY_USER", ...) before
making the API request?
```

This guard clause in `setParameter()` catches the most common Phase 6 mistake (see
"Common Mistakes" below) at the earliest possible point.

---

## Thread Safety: Why `ThreadLocal`?

`TestContext` uses `ThreadLocal<Map<String, String>>` so that parallel test runs do
not share the same context map:

```java
private static final ThreadLocal<Map<String, String>> STORE =
        ThreadLocal.withInitial(HashMap::new);
```

Each JVM thread (= each parallel Cucumber scenario runner) gets its own map.
`TestContext.clear()` is called in `@Before` hooks to wipe the map between scenarios
on the same thread, preventing leftover values from one scenario bleeding into the next.

**BOOST equivalent:** `CucumberDynamicValueExtractService` similarly scopes its context
per scenario execution.

---

## Common Mistakes

| Mistake | Symptom | Fix |
|---|---|---|
| `TestContext.set()` called **after** the API request instead of before | `IllegalStateException: no value stored in TestContext for key '…'` | Move `TestContext.set()` to **before** `given().post(…)` |
| Typo in the context key (e.g., `"CREATED_BY_USER"` vs `"createdByUser"`) | Same `IllegalStateException` | Key in `TestContext.set()` and parameter in expected JSON must match exactly |
| Registering the matcher AFTER `isEqualTo()` | `NullPointerException` or matcher not found | `.withMatcher(…)` must come **before** `.isEqualTo(…)` |
| Hard-coding an env-specific value in the expected JSON instead of using the matcher | Tests pass in dev, fail in CI | Use `contextValueMatcher` for any value that varies per environment |
| Forgetting `@Before` hook resets `TestContext` | Stale value from a previous scenario passes a test that should fail | Keep `Hooks.java` and always reset state per scenario |

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase6-parameterized-matchers.feature` | Three scenarios: single key, same file different user, multi-key in one JSON |
| `src/test/java/.../steps/Phase6ParametrizedMatchersSteps.java` | Two assertion steps — single-key and multi-key — both using one `ContextValueMatcher` instance |
| `src/test/java/.../matchers/ContextValueMatcher.java` | `implements ParametrizedMatcher`, `setParameter()`, `TestContext.get()`, `describeMismatch()` |
| `src/test/java/.../steps/CommonSteps.java` | `createBookAsUser()` — **both** `CREATED_BY_USER` and `EXPECTED_TITLE` stored before the request |
| `src/test/java/.../util/TestContext.java` | The `ThreadLocal` key/value store and the `clear()` call pattern |
| `src/test/resources/expected/phase6/create-book-response.json` | Single parameterized key: `contextValueMatcher}CREATED_BY_USER` |
| `src/test/resources/expected/phase6/create-book-response-multi-key.json` | Two parameterized keys: `EXPECTED_TITLE` and `CREATED_BY_USER` in same file |

---

## Run This Phase

```bash
mvn test -Dcucumber.filter.tags="@phase6"
```

Expected: **3 scenarios passing** (single key, same file with different user, multi-key).

---

## Run All Phases

```bash
mvn test
```

Expected: **15 scenarios, all passing.**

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

### Phase 6 Key Rules (summary)

1. Implement **both** `ParametrizedMatcher` (for `setParameter`) and `BaseMatcher` (for `describeTo`/`describeMismatch`)
2. Call `TestContext.set(key, value)` **before** the API request — never after
3. The parameter key in the expected JSON string and in `TestContext.set()` must match **exactly**
4. One registered instance handles **all** placeholders for that matcher name — `setParameter()` resets it per placeholder
5. `ThreadLocal` in `TestContext` keeps parallel scenarios isolated
