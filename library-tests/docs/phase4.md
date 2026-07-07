# Phase 4 — Built-in Type Matchers

## What You Learn

> JSONUnit ships with `${json-unit.any-*}` and `${json-unit.regex}[pattern]`
> placeholders that perform **type-level checks** without any registration.

---

## Available Built-in Placeholders

| Placeholder | Matches | Example actual value |
|---|---|---|
| `${json-unit.any-string}` | Any non-null string | `"f3a1b2c4-..."` |
| `${json-unit.any-number}` | Any numeric value | `4.5`, `200`, `3.14` |
| `${json-unit.any-boolean}` | `true` or `false` | `true` |
| `${json-unit.ignore}` | Any value, any type | `null`, `"hello"`, `42` |
| `${json-unit.ignore-element}` | Field absent or any value | — |
| `${json-unit.regex}[pattern]` | String matching Java regex | `"550e8400-..."` |

All of these are **built-in** — they require NO `.withMatcher()` registration.

---

## Why Use These Over `${json-unit.ignore}`?

`${json-unit.ignore}` says "I don't care what this field contains."

The built-in type matchers say "I care that it's a string/number/boolean,
but I don't care what the exact value is."

This is a weak assertion — `${json-unit.any-string}` passes even if
`id` is `"INVALID"` or `""` or `"not-a-uuid"`.

**When to use:** Quick sanity checks when the exact value varies and you only
need to verify the field is present and has the right type.

**When to move to custom matchers (Phase 5):**  
When you need domain-specific validation:
- `${json-unit.any-string}` passes for `id`, but doesn't verify UUID format
- `${json-unit.any-string}` passes for `createdAt`, but doesn't verify timestamp recency

---

## `${json-unit.regex}[pattern]`

Allows validating the format of a string using a Java regular expression:

```json
"id": "${json-unit.regex}[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
```

Note: the regex is placed **inside square brackets** `[...]` after the placeholder.

```json
"publishedAt": "${json-unit.regex}\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z"
```

In a JSON string, `\` must be escaped as `\\`.

**Limitation:** regex can verify format (looks like a UUID) but not semantics
(is this timestamp within the last 5 minutes?). For semantics → Phase 5.

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase4-builtin-matchers.feature` | How the placeholders appear in docstrings; regex escaping |
| `src/test/java/.../steps/Phase4BuiltinMatchersSteps.java` | Step definition — notice no `.withMatcher()` is needed |

---

## Step Definition

```java
@Then("the response should match using built-in type matchers:")
public void matchUsingBuiltinMatchers(String expectedJson) {
    assertThatJson(state.lastResponseBody)
            // No .withMatcher() calls needed!
            // ${json-unit.any-string}, ${json-unit.any-number} etc. work automatically.
            .isEqualTo(expectedJson);
}
```

The step definition is identical to Phase 1 and Phase 2 — the only difference
is in the expected JSON (the docstring in the feature file).

---

## Feature File Walk-through

### Scenario 1: type matchers

```gherkin
And the response should match using built-in type matchers:
  """
  {
    "id":        "${json-unit.any-string}",
    "title":     "Clean Code",
    "author": {
      "id":   "${json-unit.any-string}",
      "name": "Robert C. Martin"
    },
    "genres":      ["Fiction", "Adventure"],
    "publishedAt": "2023-06-01T00:00:00Z",
    "createdAt":   "${json-unit.any-string}",
    "updatedAt":   "${json-unit.any-string}",
    "createdBy":   "${json-unit.any-string}",
    "rating":      "${json-unit.any-number}",
    "available":   "${json-unit.any-boolean}",
    "isbn":        "${json-unit.ignore-element}"
  }
  """
```

### Scenario 2: regex matcher

```gherkin
  "id":    "${json-unit.regex}[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
  "publishedAt": "${json-unit.regex}\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z",
```

The regex validates the FORMAT of the string.
For `publishedAt` it confirms it's an ISO-8601 datetime.

---

## Run This Phase

```bash
mvn test -Dcucumber.filter.tags="@phase4"
```

Expected: 2 scenarios passing.

---

## What Phase 5 Adds

| Question | Phase 4 answer | Phase 5 answer |
|---|---|---|
| Is `id` a string? | `${json-unit.any-string}` ✅ | — |
| Does `id` look like a UUID? | `${json-unit.regex}[0-9a-f]{8}-...` ✅ | `${json-unit.matches:isValidUuid}` (cleaner) |
| Was `createdAt` generated recently? | ❌ impossible with regex | `${json-unit.matches:isRecentTimestamp}` ✅ |

**→ Phase 5: write custom matchers with arbitrary logic.**

