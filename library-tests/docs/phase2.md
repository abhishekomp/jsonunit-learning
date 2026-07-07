# Phase 2 — Ignoring Dynamic Fields

## What You Learn

> Use `${json-unit.ignore}` and `${json-unit.ignore-element}` as placeholders
> in the expected JSON to skip fields whose values you cannot predict.

---

## The Problem

`POST /api/books` generates these fields at runtime:

```
id        → random UUID:    "f3a1b2c4-9e8d-4c3b-a2f1-0123456789ab"
author.id → random UUID:    "d1e2f3a4-..."
createdAt → Instant.now():  "2026-06-26T11:30:45.123456789Z"
updatedAt → same as createdAt
```

You can't hard-code these in the expected JSON.
Exact matching (Phase 1) breaks.

---

## The Solution — JSONUnit Ignore Placeholders

These are special strings that JSONUnit recognises **automatically** — no
configuration or `.withMatcher()` call needed.

### `"${json-unit.ignore}"`

Put this as the **value** of a field in your expected JSON.
JSONUnit checks that the **key exists** in the actual response, but
**ignores the value** entirely.

```json
{
  "id":        "${json-unit.ignore}",
  "title":     "Effective Java",
  "createdAt": "${json-unit.ignore}"
}
```

Rule: the field **must be present** in the actual JSON.
If `id` is missing from the response, the assertion fails.

---

### `"${json-unit.ignore-element}"`

Put this as the value for a field you want to skip **completely**.
JSONUnit removes this key from the expected JSON before comparing.
The field is allowed to be **absent, null, or any value** in actual.

```json
{
  "isbn": "${json-unit.ignore-element}"
}
```

When to use `ignore-element` instead of `ignore`:
- The field might not exist in some responses (optional fields)
- The field is `null` and you simply don't want to check it

---

## The Step Definition is Unchanged

```java
@Then("the response should match ignoring dynamic fields:")
public void matchIgnoringDynamicFields(String expectedJson) {
    assertThatJson(state.lastResponseBody)
            .isEqualTo(expectedJson);   // ← exactly the same as Phase 1!
}
```

The placeholders are embedded in `expectedJson` (the docstring from the feature file).
JSONUnit recognises them automatically — **you don't write any extra Java code**.

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase2-ignoring-fields.feature` | How `${json-unit.ignore}` and `${json-unit.ignore-element}` appear in the docstring |
| `src/test/java/.../steps/Phase2IgnoringFieldsSteps.java` | The step definition — notice it's identical to Phase 1's `exactMatch()` |

---

## Feature File Walk-through

```gherkin
Scenario: Use ${json-unit.ignore} to skip dynamic fields in a POST response
  When I create a book with title "Effective Java" by author "Joshua Bloch"
  Then the response status should be 201
  And the response should match ignoring dynamic fields:
    """
    {
      "id":        "${json-unit.ignore}",    ← id must exist, value not checked
      "title":     "Effective Java",          ← checked exactly
      "author": {
        "id":   "${json-unit.ignore}",        ← author.id must exist, value not checked
        "name": "Joshua Bloch"               ← checked exactly
      },
      "createdAt": "${json-unit.ignore}",    ← must exist, value not checked
      "updatedAt": "${json-unit.ignore}",    ← must exist, value not checked
      "createdBy": "ANONYMOUS_USER",         ← checked exactly (from X-User-Id header default)
      "isbn":      "${json-unit.ignore-element}"  ← field may be absent/null, either OK
    }
    """
```

---

## BOOST Example

From `D169DC00111_SUBJECTS.json` (the real BOOST expected file you started with):

```json
{
  "paging": {
    "prev":  "${json-unit.ignore}",
    "next":  "${json-unit.ignore}",
    "limit": 5000
  },
  "subjects": [{
    "eventId": "${json-unit.ignore}",
    ...
  }]
}
```

- `prev` / `next` are pagination URLs that change dynamically → `${json-unit.ignore}`
- `eventId` is a generated ID → `${json-unit.ignore}`
- `limit: 5000` is a known static value → checked exactly

---

## Run This Phase

```bash
mvn test -Dcucumber.filter.tags="@phase2"
```

Expected: 2 scenarios passing.

---

## Limitation Discovered

`${json-unit.ignore}` is binary — it either checks the value exactly, or ignores it completely.

What if you need to verify that `id` **is a valid UUID** without knowing its exact value?
Or that `createdAt` **was generated recently** (not some arbitrary string)?

**→ Phase 4 introduces built-in type matchers, Phase 5 introduces custom matchers
   that implement arbitrary logic.**

