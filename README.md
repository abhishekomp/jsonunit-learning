# JSONUnit Learning Project

A progressive, hands-on guide to **JSONUnit** — the library used by the BOOST
healthcare platform's system tests to validate API responses.

---

## Table of Contents

1. [What is JSONUnit?](#what-is-jsonunit)
2. [Project Structure](#project-structure)
3. [Prerequisites & Setup](#prerequisites--setup)
4. [How to Run](#how-to-run)
5. [Phase 1 — Basic JSON Assertion](#phase-1--basic-json-assertion)
6. [Phase 2 — Ignoring Dynamic Fields](#phase-2--ignoring-dynamic-fields)
7. [Phase 3 — JSONUnit Options](#phase-3--jsonunit-options)
8. [Phase 4 — Built-in Type Matchers](#phase-4--built-in-type-matchers)
9. [Phase 5 — Custom Hamcrest Matchers](#phase-5--custom-hamcrest-matchers)
10. [Phase 6 — Parameterized Custom Matchers](#phase-6--parameterized-custom-matchers)
11. [How It Connects to the BOOST Project](#how-it-connects-to-the-boost-project)
12. [Quick Reference Cheat Sheet](#quick-reference-cheat-sheet)

## Companion Documents

For deeper explanations, read these alongside the phases:

| Document | What it covers |
|---|---|
| [`library-tests/CUCUMBER_CONCEPTS.md`](library-tests/CUCUMBER_CONCEPTS.md) | Cucumber fundamentals: JUnit 4 runner, `@CucumberOptions`, glue, tags, hooks, Picocontainer, `cucumber.properties`, `mvn test -Dcucumber.filter.tags` |
| [`library-tests/docs/phase1.md`](library-tests/docs/phase1.md) | Phase 1 deep-dive with code walk-through |
| [`library-tests/docs/phase2.md`](library-tests/docs/phase2.md) | Phase 2 deep-dive |
| [`library-tests/docs/phase3.md`](library-tests/docs/phase3.md) | Phase 3 deep-dive |
| [`library-tests/docs/phase4.md`](library-tests/docs/phase4.md) | Phase 4 deep-dive |
| [`library-tests/docs/phase5.md`](library-tests/docs/phase5.md) | Phase 5 deep-dive |
| [`library-tests/docs/phase6.md`](library-tests/docs/phase6.md) | Phase 6 deep-dive + full BOOST comparison |

---

## What is JSONUnit?

JSONUnit (`net.javacrumbs.json-unit`) is a Java library that makes comparing JSON
structures in tests easy and readable.

**Without JSONUnit:**
```java
// Brittle string comparison — order-sensitive, whitespace-sensitive
assertEquals("{\"title\":\"1984\",\"rating\":4.7}", response);

// Or: tedious manual parsing
ObjectMapper mapper = new ObjectMapper();
JsonNode node = mapper.readTree(response);
assertEquals("1984", node.get("title").asText());
assertEquals(4.7, node.get("rating").asDouble(), 0.001);
```

**With JSONUnit:**
```java
assertThatJson(response)
    .when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER)
    .withMatcher("isValidUuid",        new UuidMatcher())
    .withMatcher("isRecentTimestamp",  new RecentTimestampMatcher())
    .withMatcher("contextValueMatcher", new ContextValueMatcher())
    .isEqualTo(expectedJsonFromFile);
```

And the expected JSON file can say:
```json
{
  "id":        "${json-unit.matches:isValidUuid}",
  "title":     "1984",
  "createdAt": "${json-unit.matches:isRecentTimestamp}",
  "createdBy": "${json-unit.matches:contextValueMatcher}CURRENT_USER"
}
```

---

## Project Structure

```
jsonunit-learning/
│
├── README.md                          ← you are here
│
├── library-api/                       ← Spring Boot REST API (System Under Test)
│   ├── pom.xml
│   └── src/main/java/com/example/library/
│       ├── LibraryApiApplication.java
│       ├── model/
│       │   ├── Author.java
│       │   ├── Book.java
│       │   └── CreateBookRequest.java
│       ├── service/BookService.java   ← pre-seeded with 3 books + createBook()
│       └── controller/BookController.java
│
└── library-tests/                     ← Cucumber + JSONUnit tests
    ├── pom.xml
    └── src/test/
        ├── java/com/example/librarytests/
        │   ├── CucumberTestRunner.java          ← entry point
        │   ├── ScenarioState.java               ← shared state per scenario
        │   ├── hooks/Hooks.java                 ← @Before: reset state
        │   ├── util/
        │   │   ├── TestContext.java             ← thread-local key/value store
        │   │   └── ResourceLoader.java          ← load expected JSON from files
        │   ├── matchers/
        │   │   ├── UuidMatcher.java             ← Phase 5: custom simple matcher
        │   │   ├── RecentTimestampMatcher.java  ← Phase 5: custom simple matcher
        │   │   └── ContextValueMatcher.java     ← Phase 6: parameterized matcher
        │   └── steps/
        │       ├── CommonSteps.java             ← HTTP calls (shared)
        │       ├── Phase1ExactMatchingSteps.java
        │       ├── Phase2IgnoringFieldsSteps.java
        │       ├── Phase3OptionsSteps.java
        │       ├── Phase4BuiltinMatchersSteps.java
        │       ├── Phase5CustomMatchersSteps.java
        │       └── Phase6ParametrizedMatchersSteps.java
        └── resources/
            ├── cucumber.properties
            ├── features/
            │   ├── phase1-exact-matching.feature
            │   ├── phase2-ignoring-fields.feature
            │   ├── phase3-options.feature
            │   ├── phase4-builtin-matchers.feature
            │   ├── phase5-custom-matchers.feature
            │   └── phase6-parameterized-matchers.feature
            └── expected/
                ├── phase5/create-book-response.json   ← uses custom matchers
                └── phase6/create-book-response.json   ← uses parameterized matcher
```

---

## Prerequisites & Setup

- **Java 21** (`java -version`)
- **Maven 3.8+** (`mvn -version`)
- No database required — the API uses in-memory storage

---

## How to Run

### Step 1 — Start the Library API

```bash
cd library-api
mvn spring-boot:run
```

Leave this running. The API starts on **http://localhost:8080**.

You can verify it works:
```bash
curl http://localhost:8080/api/books | python3 -m json.tool
```

### Step 2 — Run all Cucumber tests

In a new terminal:
```bash
cd library-tests
mvn test
```

### Run a single phase

```bash
# Phase 1 only
mvn test -Dcucumber.filter.tags="@phase1"

# Phase 6 only
mvn test -Dcucumber.filter.tags="@phase6"

# Multiple phases
mvn test -Dcucumber.filter.tags="@phase1 or @phase2"
```

**What does `-Dcucumber.filter.tags="@phase1"` mean?**  
`-D` sets a Java system property at runtime.  
`cucumber.filter.tags` is a Cucumber property that **overrides** the default tag filter
declared in `@CucumberOptions`. Without it, the default `tags = "not @wip"` applies.  
### View the HTML report

After running tests, open:
```
library-tests/target/cucumber-report.html
```

### `cucumber.properties` — what it is

`library-tests/src/test/resources/cucumber.properties` is loaded automatically
by Cucumber at startup (it's on the test classpath). This project uses it to
suppress the "Share your Cucumber Report" banner:
```properties
cucumber.publish.quiet=true
```
→ See [`library-tests/CUCUMBER_CONCEPTS.md`](library-tests/CUCUMBER_CONCEPTS.md#cucumberproperties--what-it-is-and-when-its-used) for all available settings.

---

## Phase 1 — Basic JSON Assertion

**File:** `features/phase1-exact-matching.feature`  
**Steps:** `Phase1ExactMatchingSteps.java`

### The core API

```java
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;

assertThatJson(actualJson).isEqualTo(expectedJson);
```

That's it. JSONUnit parses both strings as JSON and compares the trees.

### Why it's better than string comparison

| Scenario | String assertEquals | assertThatJson |
|---|---|---|
| Different key order | ❌ Fails | ✅ Passes |
| Extra whitespace | ❌ Fails | ✅ Passes |
| `4.20` vs `4.2` | ❌ Fails | ✅ Passes |
| Error message | "expected X but was Y" (entire string) | "Different value at path `$.author.name`" |

### Example

```gherkin
When I request the book with id "11111111-1111-1111-1111-111111111111"
Then the response should exactly match:
  """
  {
    "id":    "11111111-1111-1111-1111-111111111111",
    "title": "The Great Gatsby",
    ...
  }
  """
```

### inPath() — assert a single field

```java
assertThatJson(response)
    .inPath("$.author.name")
    .isEqualTo("\"F. Scott Fitzgerald\"");
```

### Limitation discovered in Phase 1

This works great for **static data** (fixed UUIDs, fixed timestamps).  
But POST /api/books generates a **random UUID** for `id` and **`Instant.now()`** for `createdAt`.  
You cannot hard-code these in the expected JSON → move to Phase 2.

---

## Phase 2 — Ignoring Dynamic Fields

**File:** `features/phase2-ignoring-fields.feature`  
**Steps:** `Phase2IgnoringFieldsSteps.java`

### Problem

```json
// Expected:
{ "id": "???" }   ← you don't know this UUID

// Actual:
{ "id": "f3a1b2c4-9e8d-4c3b-a2f1-0123456789ab" }
```

### Solution: `${json-unit.ignore}`

Put this as the **value** in your expected JSON. JSONUnit verifies the **key exists**
but skips value comparison entirely.

```json
{
  "id":        "${json-unit.ignore}",
  "title":     "Effective Java",
  "createdAt": "${json-unit.ignore}",
  "updatedAt": "${json-unit.ignore}",
  "author": {
    "id":   "${json-unit.ignore}",
    "name": "Joshua Bloch"
  }
}
```

**Rule:** The field **must be present** in the actual JSON. The value doesn't matter.

### `${json-unit.ignore-element}`

Skips the key AND value — the field **does not need to exist** in the actual JSON.

```json
{
  "isbn": "${json-unit.ignore-element}"
}
```

Use this when a field might be completely absent from the response in some cases.

### No code change needed!

These are **built-in placeholders** — JSONUnit recognises them automatically.  
Your step definition calls `assertThatJson(response).isEqualTo(expectedJson)` exactly
as in Phase 1.

### BOOST example

From `D169DC00111_SUBJECTS.json`:
```json
{
  "paging": {
    "prev": "${json-unit.ignore}",
    "next": "${json-unit.ignore}"
  },
  "subjects": [
    {
      "eventId": "${json-unit.ignore}"
    }
  ]
}
```

---

## Phase 3 — JSONUnit Options

**File:** `features/phase3-options.feature`  
**Steps:** `Phase3OptionsSteps.java`

Options are enabled via `.when(Option.XYZ)` on the fluent builder:

```java
assertThatJson(response)
    .when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER)
    .isEqualTo(expectedJson);
```

### `IGNORING_ARRAY_ORDER`

Arrays are compared as **sets** — element position is irrelevant.

```java
import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;

assertThatJson(response)
    .when(IGNORING_ARRAY_ORDER)
    .isEqualTo("""
        { "genres": ["Novel", "Classic", "Literary Fiction"] }
        """);
// Passes even if API returns ["Literary Fiction", "Classic", "Novel"]
```

**When to use:** Any time an API may return list items in non-deterministic order
(e.g. database-sorted, parallel processing, set-based storage).

### `TREATING_NULL_AS_ABSENT`

`null` in the actual response == field not present.  
The expected JSON can simply **omit** the nullable field.

```java
import static net.javacrumbs.jsonunit.core.Option.TREATING_NULL_AS_ABSENT;

// Actual response: { "title": "1984", "isbn": null }
// Expected JSON:   { "title": "1984" }   ← no isbn key

assertThatJson(response)
    .when(TREATING_NULL_AS_ABSENT)
    .isEqualTo("""{ "title": "1984" }""");
// PASSES — isbn:null treated same as isbn absent
```

### `IGNORING_EXTRA_FIELDS`

Actual JSON may have **more fields** than expected. Extra fields are ignored.  
You write a **partial expected JSON** — only the fields you care about.

```java
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;

// Actual: { "id": "...", "title": "1984", "rating": 4.7, "createdAt": "...", ... }
// Expected: { "title": "1984" }  ← only checking the title

assertThatJson(response)
    .when(IGNORING_EXTRA_FIELDS)
    .isEqualTo("""{ "title": "1984" }""");
// PASSES — all extra fields silently ignored
```

### Combining options (BOOST style)

```java
assertThatJson(response)
    .when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER, IGNORING_EXTRA_FIELDS)
    .isEqualTo(expectedJson);
```

**This is exactly what BOOST's `JsonDynamicValuesAssertionService` does.**

---

## Phase 4 — Built-in Type Matchers

**File:** `features/phase4-builtin-matchers.feature`  
**Steps:** `Phase4BuiltinMatchersSteps.java`

No registration required — these placeholders are built into JSONUnit:

| Placeholder | Matches |
|---|---|
| `${json-unit.any-string}` | Any non-null string |
| `${json-unit.any-number}` | Any numeric value |
| `${json-unit.any-boolean}` | `true` or `false` |
| `${json-unit.ignore}` | Any value (covered in Phase 2) |
| `${json-unit.ignore-element}` | Field absent or any value (Phase 2) |
| `${json-unit.regex}[pattern]` | String matching Java regex pattern |

### Example

```json
{
  "id":        "${json-unit.any-string}",
  "title":     "Effective Java",
  "rating":    "${json-unit.any-number}",
  "available": "${json-unit.any-boolean}",
  "isbn":      "${json-unit.regex}[0-9]{3}-[0-9]-[0-9]+"
}
```

```java
assertThatJson(response)
    .isEqualTo(expectedJson);  // No .withMatcher() needed!
```

### When to move to custom matchers (Phase 5)

`${json-unit.any-string}` verifies type but not format.  
`${json-unit.regex}[...]` verifies format but not semantics.  
Neither can answer: *"Is this timestamp from the last 5 minutes?"*  
→ Use a custom `RecentTimestampMatcher` in Phase 5.

---

## Phase 5 — Custom Hamcrest Matchers

**File:** `features/phase5-custom-matchers.feature`  
**Steps:** `Phase5CustomMatchersSteps.java`

### How to write a custom matcher

```java
import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;

public class UuidMatcher extends BaseMatcher<Object> {

    private static final Pattern UUID_PATTERN = Pattern.compile(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
        Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean matches(Object actual) {          // ← your logic
        if (!(actual instanceof String s)) return false;
        return UUID_PATTERN.matcher(s).matches();
    }

    @Override
    public void describeTo(Description d) {          // ← shown in assertion output
        d.appendText("a valid UUID string");
    }
}
```

### How to register and use it

```java
assertThatJson(response)
    .withMatcher("isValidUuid",       new UuidMatcher())
    .withMatcher("isRecentTimestamp", new RecentTimestampMatcher())
    .isEqualTo(expectedJson);
```

```json
{
  "id":        "${json-unit.matches:isValidUuid}",
  "createdAt": "${json-unit.matches:isRecentTimestamp}"
}
```

**Pattern:**  `${json-unit.matches:` + **registeredName** + `}`

### Expected JSON as a file (BOOST style)

In Phase 5 the expected JSON is loaded from `src/test/resources/expected/phase5/create-book-response.json`:

```json
{
  "id":        "${json-unit.matches:isValidUuid}",
  "title":     "Effective Java",
  "author": {
    "id":   "${json-unit.matches:isValidUuid}",
    "name": "Joshua Bloch"
  },
  "createdAt": "${json-unit.matches:isRecentTimestamp}",
  "updatedAt": "${json-unit.matches:isRecentTimestamp}",
  "createdBy": "ANONYMOUS_USER",
  "rating":    4.5
}
```

This mirrors the BOOST pattern where expected JSON lives in:
```
src/test/resources/com.az.ip.dmdp.systemtest.cucumber.studypod.features/edc/expected/
    subjectdetails/D169DC00111_SUBJECTS.json
```

---

## Phase 6 — Parameterized Custom Matchers

**File:** `features/phase6-parameterized-matchers.feature`  
**Steps:** `Phase6ParametrizedMatchersSteps.java`  
**Matcher:** `ContextValueMatcher.java`

This is the most powerful JSONUnit feature and the **exact pattern used by BOOST**.

### The problem with simple custom matchers

The `createdBy` field contains the **user ID** passed in the `X-User-Id` header.  
The test *chooses* which user ID to send, but the expected JSON file **can't be
hard-coded** because the user ID differs per environment, per user, per test run.

### Solution: `ParametrizedMatcher`

A parameterized matcher receives a **parameter string** from the expected JSON,
**before** `matches()` is called.

```
"${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
                                         ^^^^^^^^^^^^^^^^
                                         │
                                         └─ JSONUnit calls setParameter("CREATED_BY_USER")
```

```java
import net.javacrumbs.jsonunit.core.ParametrizedMatcher;
import org.hamcrest.BaseMatcher;

public class ContextValueMatcher extends BaseMatcher<Object>
        implements ParametrizedMatcher {   // ← implement this interface

    private String expectedValue;

    @Override
    public void setParameter(String parameter) {
        // parameter = "CREATED_BY_USER"
        this.expectedValue = TestContext.get(parameter); // ← look up stored value
    }

    @Override
    public boolean matches(Object actual) {
        return expectedValue != null && expectedValue.equals(actual);
    }
}
```

### The full flow

```
Test step:
  When I create a book ... as user "api-tester-42"
       ↓
  CommonSteps.createBookAsUser():
    TestContext.set("CREATED_BY_USER", "api-tester-42")   ← store BEFORE the request
    POST /api/books with X-User-Id: api-tester-42

API response:
  { "createdBy": "api-tester-42", ... }

Assertion step:
  Then the response should match the Phase 6 expected file "..."
       ↓
  Phase6Steps loads expected/phase6/create-book-response.json:
  { "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER" }
       ↓
  assertThatJson(response)
      .withMatcher("contextValueMatcher", new ContextValueMatcher())
      .isEqualTo(expectedJson)
       ↓
  JSONUnit sees the placeholder, calls:
    contextValueMatcher.setParameter("CREATED_BY_USER")
    → expectedValue = TestContext.get("CREATED_BY_USER") = "api-tester-42"
    contextValueMatcher.matches("api-tester-42")  →  true  ✓
```

### The Phase 6 expected JSON file

```json
{
  "id":        "${json-unit.matches:isValidUuid}",
  "title":     "${json-unit.any-string}",
  "createdAt": "${json-unit.matches:isRecentTimestamp}",
  "updatedAt": "${json-unit.matches:isRecentTimestamp}",
  "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
}
```

This **same file** works with ANY user ID — it resolves the expected value at
runtime from `TestContext`.

---

## How It Connects to the BOOST Project

### Direct mapping

| This project | BOOST project |
|---|---|
| `ContextValueMatcher` | `DynamicValueMatcher` |
| `TestContext` | `CucumberDynamicValueExtractService` |
| `RecentTimestampMatcher` | `TimestampRunningPeriodMatcher` |
| `UuidMatcher` | `UuidMatcher` (commons-test-approvals) |
| `ResourceLoader` | `TestResourceService` |
| `ScenarioState` | `TestSessionService` / request context |
| `Phase6ParametrizedMatchersSteps.java` | `JsonDynamicValuesAssertionService.java` |

### BOOST's actual expected JSON (D169DC00111_SUBJECTS.json)

```json
{
  "paging": {
    "prev":  "${json-unit.ignore}",
    "next":  "${json-unit.ignore}",
    "limit": 5000
  },
  "subjects": [{
    "eCode": "E1690011",
    "eventId": "${json-unit.ignore}",
    "visitDetails": [{
      "syncedAt": "${json-unit.matches:timestampRunningPeriodMatcher}"
    }],
    "audit": {
      "createdAt":    "${json-unit.matches:timestampRunningPeriodMatcher}",
      "createdBy":    "${json-unit.matches:dynamicValueMatcher}USER_ID:SERVICE_STUDY_ADMIN",
      "lastModified": "${json-unit.matches:timestampRunningPeriodMatcher}",
      "modifiedBy":   "${json-unit.matches:dynamicValueMatcher}USER_ID:SERVICE_STUDY_ADMIN"
    }
  }]
}
```

Decoded:
- `${json-unit.ignore}` → field exists but value not checked (Phase 2)
- `${json-unit.matches:timestampRunningPeriodMatcher}` → custom matcher, no parameter (Phase 5)
- `${json-unit.matches:dynamicValueMatcher}USER_ID:SERVICE_STUDY_ADMIN` → parameterized matcher (Phase 6)
  - Parameter `USER_ID:SERVICE_STUDY_ADMIN` is resolved by `CucumberDynamicValueExtractService`
  - It looks up the actual UUID of the `SERVICE_STUDY_ADMIN` user from the authentication context

### BOOST's registration (JsonDynamicValuesAssertionService.java)

```java
assertThatJson(actualResponse)
    .when(TREATING_NULL_AS_ABSENT)
    .when(IGNORING_ARRAY_ORDER)
    .withMatcher("dynamicValueMatcher",           new DynamicValueMatcher(cucumberDynamicValueExtractService))
    .withMatcher("timestampRunningPeriodMatcher", new TimestampRunningPeriodMatcher(testSessionService))
    .withMatcher("isMongoObjectId",               new MongoObjectIdMatcher())
    .withMatcher("isUUID",                        new UuidMatcher())
    .withMatcher("isUtcDateTime",                 new UtcDateTimeMatcher())
    .isEqualTo(expectedJsonFromFile);
```

---

## Quick Reference Cheat Sheet

```java
// ── Imports ─────────────────────────────────────────────────────────────────
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.core.Option.*;

// ── Phase 1: Basic ───────────────────────────────────────────────────────────
assertThatJson(actual).isEqualTo(expected);

// ── Phase 2: Ignore placeholders (in expected JSON string) ──────────────────
// "${json-unit.ignore}"          → field must exist, value not checked
// "${json-unit.ignore-element}"  → field may be absent, fully skipped

// ── Phase 3: Options ─────────────────────────────────────────────────────────
assertThatJson(actual)
    .when(TREATING_NULL_AS_ABSENT)   // null == absent
    .when(IGNORING_ARRAY_ORDER)      // arrays as sets
    .when(IGNORING_EXTRA_FIELDS)     // partial expected JSON
    .isEqualTo(expected);

// ── Phase 4: Built-in type matchers (in expected JSON string) ────────────────
// "${json-unit.any-string}"
// "${json-unit.any-number}"
// "${json-unit.any-boolean}"
// "${json-unit.regex}[myPattern]"

// ── Phase 5: Custom simple matcher ──────────────────────────────────────────
assertThatJson(actual)
    .withMatcher("isValidUuid",       new UuidMatcher())
    .withMatcher("isRecentTimestamp", new RecentTimestampMatcher())
    .isEqualTo(expected);
// In expected JSON: "${json-unit.matches:isValidUuid}"

// ── Phase 6: Parameterized matcher ──────────────────────────────────────────
// Implement: extends BaseMatcher<Object> implements ParametrizedMatcher
// Override:  setParameter(String param)  ← called before matches()
TestContext.set("MY_KEY", runtimeValue);      // before the API call
assertThatJson(actual)
    .withMatcher("contextValueMatcher", new ContextValueMatcher())
    .isEqualTo(expected);
// In expected JSON: "${json-unit.matches:contextValueMatcher}MY_KEY"

// ── Combining everything (real-world BOOST style) ────────────────────────────
assertThatJson(actual)
    .when(TREATING_NULL_AS_ABSENT, IGNORING_ARRAY_ORDER)
    .withMatcher("isValidUuid",         new UuidMatcher())
    .withMatcher("isRecentTimestamp",   new RecentTimestampMatcher())
    .withMatcher("contextValueMatcher", new ContextValueMatcher())
    .isEqualTo(ResourceLoader.load("expected/myFeature/response.json"));
```

---

## Maven Dependency

```xml
<dependency>
    <groupId>net.javacrumbs.json-unit</groupId>
    <artifactId>json-unit-assertj</artifactId>
    <version>2.38.0</version>
    <scope>test</scope>
</dependency>
```

