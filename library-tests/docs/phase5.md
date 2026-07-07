# Phase 5 — Custom Hamcrest Matchers

## What You Learn

> Write your own matcher class (extending `BaseMatcher<T>`) and register it
> with JSONUnit via `.withMatcher("name", new MyMatcher())`.
> Use it in expected JSON as `"${json-unit.matches:name}"`.

---

## The Recipe (5 steps)

```
1. Create class  extends BaseMatcher<Object>
2. Override      boolean matches(Object actual)     ← your logic
3. Override      void describeTo(Description d)     ← what was expected
4. Register      .withMatcher("myName", new MyMatcher())
5. Use in JSON   "${json-unit.matches:myName}"
```

---

## Matcher 1: `UuidMatcher`

**File:** `src/test/java/.../matchers/UuidMatcher.java`

```java
public class UuidMatcher extends BaseMatcher<Object> {

    private static final Pattern UUID_PATTERN = Pattern.compile(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
        Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean matches(Object actual) {
        if (!(actual instanceof String s)) return false;
        return UUID_PATTERN.matcher(s).matches();   // ← your domain logic
    }

    @Override
    public void describeTo(Description description) {
        description.appendText("a valid UUID string (xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx)");
    }

    @Override
    public void describeMismatch(Object item, Description description) {
        description.appendText("was ").appendValue(item)
                   .appendText(" which is not a valid UUID");
    }
}
```

**Why better than `${json-unit.regex}[0-9a-f]{8}-...`?**
- The regex is encapsulated in one place, reusable across any number of expected JSON files
- The error message is human-readable ("was X which is not a valid UUID")
- The regex in the JSON file would be long and hard to read

---

## Matcher 2: `RecentTimestampMatcher`

**File:** `src/test/java/.../matchers/RecentTimestampMatcher.java`

```java
public class RecentTimestampMatcher extends BaseMatcher<Object> {

    @Override
    public boolean matches(Object actual) {
        if (!(actual instanceof String s)) return false;
        try {
            Instant timestamp  = Instant.parse(s);
            Instant lowerBound = Instant.now().minus(5, ChronoUnit.MINUTES);
            Instant upperBound = Instant.now().plusSeconds(10);

            return timestamp.isAfter(lowerBound) && timestamp.isBefore(upperBound);
        } catch (DateTimeParseException e) {
            return false;   // not an ISO-8601 timestamp at all
        }
    }

    @Override
    public void describeTo(Description description) {
        description.appendText("a recent ISO-8601 timestamp (within the last 5 minutes)");
    }
}
```

**This is impossible with `${json-unit.regex}`** — you can't express
"this string, when parsed as a date, is within the last 5 minutes" as a regex.

**BOOST equivalent:** `TimestampRunningPeriodMatcher` — same concept, used as
`"${json-unit.matches:timestampRunningPeriodMatcher}"` in BOOST expected files.

---

## Registration and Use

```java
// Phase5CustomMatchersSteps.java

@Then("the response should match the Phase 5 expected file {string}")
public void matchUsingCustomMatchers(String expectedFilePath) {
    String expectedJson = ResourceLoader.load(expectedFilePath);   // ← load from file

    assertThatJson(state.lastResponseBody)
            .when(TREATING_NULL_AS_ABSENT)
            .withMatcher("isValidUuid",       new UuidMatcher())           // ← register
            .withMatcher("isRecentTimestamp", new RecentTimestampMatcher()) // ← register
            .isEqualTo(expectedJson);
}
```

The matcher name in `.withMatcher("isValidUuid", ...)` must exactly match
the name used in the JSON: `"${json-unit.matches:isValidUuid}"`.

---

## Expected JSON File

**File:** `src/test/resources/expected/phase5/create-book-response.json`

```json
{
  "id":        "${json-unit.matches:isValidUuid}",
  "title":     "Effective Java",
  "author": {
    "id":   "${json-unit.matches:isValidUuid}",
    "name": "Joshua Bloch"
  },
  "genres":      ["Fiction", "Adventure"],
  "publishedAt": "2023-06-01T00:00:00Z",
  "createdAt":   "${json-unit.matches:isRecentTimestamp}",
  "updatedAt":   "${json-unit.matches:isRecentTimestamp}",
  "createdBy":   "ANONYMOUS_USER",
  "rating":      4.5,
  "available":   true,
  "isbn":        null
}
```

Notice this is a **file** — not a docstring in the feature file.
This mirrors the BOOST pattern where expected JSON lives in the `expected/` folder
alongside the feature files.

**BOOST equivalent:**
```
systemtest-cucumber-studypod/src/test/resources/
    com.az.ip.dmdp.systemtest.cucumber.studypod.features/
        edc/expected/subjectdetails/D169DC00111_SUBJECTS.json
```

---

## Files to Read

| File | What to look for |
|---|---|
| `src/test/resources/features/phase5-custom-matchers.feature` | How the expected file path is passed to the step |
| `src/test/java/.../steps/Phase5CustomMatchersSteps.java` | `ResourceLoader.load()` + `.withMatcher()` registration |
| `src/test/java/.../matchers/UuidMatcher.java` | The matcher implementation |
| `src/test/java/.../matchers/RecentTimestampMatcher.java` | The matcher implementation |
| `src/test/resources/expected/phase5/create-book-response.json` | The expected JSON template |

---

## Run This Phase

```bash
mvn test -Dcucumber.filter.tags="@phase5"
```

Expected: 1 scenario passing.

---

## Limitation Discovered

`UuidMatcher` and `RecentTimestampMatcher` are "parameterless" — every `id` field
uses the exact same UUID check, and every `createdAt` uses the same timestamp check.

But what about the `createdBy` field?  
It should match the user ID **we chose to send** in the `X-User-Id` header.
That value varies per test run / environment — we can't hard-code it.

We need a matcher that **receives a parameter** at assertion time and uses it to
look up the expected value from our test context.

**→ Phase 6: parameterized matchers — the `ParametrizedMatcher` interface.**

