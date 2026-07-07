# Phase 1 — Basic JSON Assertion

## What You Learn

> `assertThatJson(actual).isEqualTo(expected)` is the entry point for JSONUnit.
> It compares two JSON strings as **parsed trees**, not as raw strings.

---

## The Problem with Plain String Comparison

Suppose you store the expected response as a String and compare with `assertEquals`:

```java
String expected = "{\"title\":\"The Great Gatsby\",\"rating\":4.2}";
String actual   = apiClient.getBook("11111111-...");

assertEquals(expected, actual);   // ❌ might fail even when correct!
```

This breaks because:
- API might return keys in a different order: `{"rating":4.2,"title":"The Great Gatsby"}`
- API might format the number differently: `4.20` vs `4.2`
- Extra whitespace or newlines cause a mismatch

### JSONUnit solves all of these

```java
assertThatJson(actual).isEqualTo(expected);   // ✅ compares JSON trees
```

JSONUnit parses both strings into JSON trees before comparing, so:
- Key order does not matter
- `4.20 == 4.2`
- Whitespace is ignored
- On failure it tells you **exactly which JSON path differs**

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase1-exact-matching.feature` | Three scenarios — notice the docstring `"""` syntax for inline expected JSON |
| `src/test/java/.../steps/Phase1ExactMatchingSteps.java` | `assertThatJson()` usage; `inPath()` for single-field assertions |

---

## Key Code

### The core assertion

```java
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;

@Then("the response should exactly match:")
public void exactMatch(String expectedJson) {   // ← docstring arrives as String
    assertThatJson(state.lastResponseBody)
            .isEqualTo(expectedJson);
}
```

`assertThatJson()` returns a `ConfigurableJsonAssert` — a fluent builder.
In Phase 1 we only call `.isEqualTo()` — the simplest possible use.
Phases 2–6 add options and matchers to this builder chain.

### Single-field assertion with `inPath()`

```java
@Then("the JSON field {string} should be {string}")
public void fieldShouldBeString(String jsonPath, String expected) {
    assertThatJson(state.lastResponseBody)
            .inPath("$." + jsonPath)   // e.g. "$.author.name"
            .isEqualTo("\"" + expected + "\"");
}
```

`inPath("$.author.name")` navigates into the JSON tree and asserts only that node.
The JSONPath `$.` prefix means "root of the document".

---

## Feature File Walk-through

```gherkin
@phase1
Feature: Phase 1 - Basic JSON Assertion

  Scenario: Compare a complete book response with exact JSON matching
    When I request the book with id "11111111-1111-1111-1111-111111111111"
    Then the response status should be 200
    And the response should exactly match:       ← step with docstring
      """
      {
        "id": "11111111-1111-1111-1111-111111111111",
        "title": "The Great Gatsby",
        ...
      }
      """
```

Why does this work?  
Book 1 has **fixed** UUID and **fixed** timestamps — these are pre-seeded in
`BookService.seed()` so the exact values are predictable.

Scenario 2 shows that **key order** in the expected JSON doesn't matter.  
Scenario 3 shows `inPath()` for asserting one field at a time.

---

## Run This Phase

```bash
# Start the API (if not already running)
cd ../library-api && mvn spring-boot:run

# Run Phase 1 tests
cd ../library-tests && mvn test -Dcucumber.filter.tags="@phase1"
```

Expected output:
```
Scenario: Compare a complete book response with exact JSON matching      ✅
Scenario: Key ordering in expected JSON does not matter                  ✅
Scenario: Navigate into nested JSON with inPath() to assert a single field ✅
Tests run: 3, Failures: 0
```

---

## What Breaks This

Try changing the expected `title` in the feature file to a wrong value:
```gherkin
"title": "The Wrong Title",
```

JSONUnit error message:
```
JSON documents are different:
Different value found in node "title", expected: <"The Wrong Title"> but was: <"The Great Gatsby">.
```

Notice: it tells you **exactly** which path (`title`) has the wrong value.
Compare this to a plain string assertion where you'd get the entire JSON strings dumped.

---

## Limitation Discovered

Phase 1 only works for **static data** (pre-seeded books with known UUIDs/timestamps).

When you call `POST /api/books`, the response contains:
- `id`: a random UUID you cannot predict
- `createdAt`, `updatedAt`: the current timestamp

Exact matching on these fields will fail every time.

**→ Move to Phase 2 to learn how to handle dynamic fields.**

