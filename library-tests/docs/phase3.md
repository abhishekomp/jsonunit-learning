# Phase 3 — JSONUnit Options

## What You Learn

> Options control **how** JSONUnit compares two JSON documents.
> They are enabled by calling `.when(Option.XYZ)` on the assertion builder.

---

## The Three Key Options

### Option 1: `IGNORING_ARRAY_ORDER`

```java
import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;

assertThatJson(actual)
        .when(IGNORING_ARRAY_ORDER)
        .isEqualTo(expected);
```

Compares arrays as **sets** — element position is irrelevant.

**Without the option:**
```json
Actual:   ["Classic", "Novel", "Literary Fiction"]
Expected: ["Literary Fiction", "Novel", "Classic"]
→ FAILS (different order)
```

**With the option:**
```json
Actual:   ["Classic", "Novel", "Literary Fiction"]
Expected: ["Literary Fiction", "Novel", "Classic"]
→ PASSES (same elements, order ignored)
```

**When to use:** Any time an API may return list items in non-deterministic order —
database query results, parallel processing, set-based storage.

---

### Option 2: `TREATING_NULL_AS_ABSENT`

```java
import static net.javacrumbs.jsonunit.core.Option.TREATING_NULL_AS_ABSENT;

assertThatJson(actual)
        .when(TREATING_NULL_AS_ABSENT)
        .isEqualTo(expected);
```

`null` in the actual JSON is treated the same as the key being absent.
The expected JSON can simply **omit** the nullable field.

**Without the option:**
```json
Actual:   { "title": "1984", "isbn": null }
Expected: { "title": "1984" }
→ FAILS: "Extra key in actual: isbn"
```

**With the option:**
```json
Actual:   { "title": "1984", "isbn": null }
Expected: { "title": "1984" }
→ PASSES (null == absent)
```

**When to use:** Optional fields that may be `null` in some responses.
Cleaner than writing `"isbn": "${json-unit.ignore-element}"` everywhere.

---

### Option 3: `IGNORING_EXTRA_FIELDS`

```java
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;

assertThatJson(actual)
        .when(IGNORING_EXTRA_FIELDS)
        .isEqualTo(expected);
```

The actual JSON may have **more fields** than the expected JSON.
Extra fields in actual are silently ignored — you write a "partial" expected JSON.

**Without the option:**
```json
Actual:   { "id": "...", "title": "1984", "rating": 4.7, "createdAt": "..." }
Expected: { "title": "1984" }
→ FAILS: "Extra keys in actual: id, rating, createdAt"
```

**With the option:**
```json
Actual:   { "id": "...", "title": "1984", "rating": 4.7, "createdAt": "..." }
Expected: { "title": "1984" }
→ PASSES (extra fields ignored)
```

**When to use:** "Smoke check" scenarios where you only care about a few key fields.
Avoids having to list every field in the expected JSON.

---

## Combining Options

Multiple options can be combined in a single `.when()` call:

```java
assertThatJson(actual)
        .when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER, IGNORING_EXTRA_FIELDS)
        .isEqualTo(expected);
```

**This is the real-world BOOST style.**  
BOOST's `JsonDynamicValuesAssertionService` applies `TREATING_NULL_AS_ABSENT` and
`IGNORING_ARRAY_ORDER` on every single assertion:

```java
// From BOOST's JsonDynamicValuesAssertionService.java
assertThatJson(actualResponse)
    .when(TREATING_NULL_AS_ABSENT)
    .when(IGNORING_ARRAY_ORDER)
    .withMatcher(...)
    .isEqualTo(expectedJsonFromFile);
```

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase3-options.feature` | Four scenarios, each with a different option (read the comments!) |
| `src/test/java/.../steps/Phase3OptionsSteps.java` | One assertion method per option, showing where `.when()` is added |

---

## Step Definitions

```java
// IGNORING_ARRAY_ORDER
@Then("the response should match ignoring array order:")
public void matchIgnoringArrayOrder(String expectedJson) {
    assertThatJson(state.lastResponseBody)
            .when(IGNORING_ARRAY_ORDER)      // ← added here
            .isEqualTo(expectedJson);
}

// TREATING_NULL_AS_ABSENT
@Then("the response should match treating null as absent:")
public void matchTreatingNullAsAbsent(String expectedJson) {
    assertThatJson(state.lastResponseBody)
            .when(TREATING_NULL_AS_ABSENT)   // ← added here
            .isEqualTo(expectedJson);
}

// IGNORING_EXTRA_FIELDS
@Then("the response should match ignoring extra fields:")
public void matchIgnoringExtraFields(String expectedJson) {
    assertThatJson(state.lastResponseBody)
            .when(IGNORING_EXTRA_FIELDS)     // ← added here
            .isEqualTo(expectedJson);
}
```

---

## Run This Phase

```bash
mvn test -Dcucumber.filter.tags="@phase3"
```

Expected: 4 scenarios passing.

---

## Note: `IGNORING_EXTRA_FIELDS` vs `IGNORING_EXTRA_ARRAY_ITEMS`

`IGNORING_EXTRA_FIELDS` applies to **JSON objects** (curly braces `{}`).
For arrays, there is a separate option: `IGNORING_EXTRA_ARRAY_ITEMS`.

```java
// Actual array:   [1, 2, 3, 4, 5]
// Expected array: [1, 2, 3]

assertThatJson(actual)
    .when(IGNORING_EXTRA_ARRAY_ITEMS)   // ← ignores items 4 and 5
    .isEqualTo("[1, 2, 3]");            // PASSES
```

This distinction is why the "Combining all three options" scenario in the feature
file lists all 3 genres — `IGNORING_EXTRA_FIELDS` alone would not skip extra array items.

---

## Limitation Discovered

Options help with array ordering, nulls, and extra fields — but still can't handle
"what type is this field?" or "is this timestamp recent?".

**→ Phase 4 introduces built-in type matchers.**

