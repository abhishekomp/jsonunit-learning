# Cucumber Concepts — Everything You Need for This Project

This document covers every Cucumber/JUnit concept used in `library-tests`.
Read it once before diving into the phases, and refer back to specific sections as needed.

---

## Table of Contents

1. [What is Cucumber?](#what-is-cucumber)
2. [Project Anatomy](#project-anatomy)
3. [JUnit 4 — The Test Runner](#junit-4--the-test-runner)
4. [Why JUnit 4 (Not JUnit 5)?](#why-junit-4-not-junit-5)
5. [CucumberTestRunner.java — Explained Line by Line](#cucumbertestrunner---explained-line-by-line)
6. [Gherkin — Feature Files Explained](#gherkin--feature-files-explained)
7. [Step Definitions — Connecting Gherkin to Java](#step-definitions--connecting-gherkin-to-java)
8. [Tags — Organising and Filtering Scenarios](#tags--organising-and-filtering-scenarios)
9. [Running Tests with Tag Filters](#running-tests-with-tag-filters)
10. [cucumber.properties — What It Is and When It's Used](#cucumberproperties--what-it-is-and-when-its-used)
11. [Hooks — @Before and @After](#hooks---before-and-after)
12. [Picocontainer — Sharing State Between Step Defs](#picocontainer--sharing-state-between-step-defs)
13. [How a Test Run Flows — End to End](#how-a-test-run-flows--end-to-end)
14. [BOOST Connection](#boost-connection)

---

## What is Cucumber?

Cucumber is a **Behaviour Driven Development (BDD)** testing framework.
It lets you write tests in **plain English** (Gherkin syntax) and connect each
English sentence to a Java method (step definition).

```
Feature file (Gherkin)         Step Definition (Java)
─────────────────────────      ──────────────────────────────────────
When I request the book        @When("I request the book with id {string}")
     with id "11111..."  ────► public void requestBookById(String id) {
                                   // actual Java code here
                               }
```

The benefit: tests read like documentation. A non-developer can read a feature
file and understand exactly what is being tested.

---

## Project Anatomy

```
library-tests/
│
├── pom.xml                                   ← declares Cucumber, JSONUnit, RestAssured
│
├── CUCUMBER_CONCEPTS.md                      ← you are here
├── docs/
│   ├── phase1.md  … phase6.md               ← per-phase learning guides
│
└── src/test/
    ├── java/com/example/librarytests/
    │   │
    │   ├── CucumberTestRunner.java           ← entry point (JUnit 4)
    │   ├── ScenarioState.java                ← shared state POJO
    │   │
    │   ├── hooks/
    │   │   └── Hooks.java                    ← @Before lifecycle hook
    │   │
    │   ├── util/
    │   │   ├── TestContext.java              ← thread-local key/value store
    │   │   └── ResourceLoader.java          ← loads expected JSON files
    │   │
    │   ├── matchers/
    │   │   ├── UuidMatcher.java             ← Phase 5
    │   │   ├── RecentTimestampMatcher.java  ← Phase 5
    │   │   └── ContextValueMatcher.java     ← Phase 6
    │   │
    │   └── steps/
    │       ├── CommonSteps.java             ← HTTP calls (shared)
    │       └── Phase1…Phase6Steps.java      ← JSONUnit assertions per phase
    │
    └── resources/
        ├── cucumber.properties              ← Cucumber runtime settings  ← READ THIS
        ├── features/
        │   ├── phase1-exact-matching.feature
        │   ├── phase2-ignoring-fields.feature
        │   ├── phase3-options.feature
        │   ├── phase4-builtin-matchers.feature
        │   ├── phase5-custom-matchers.feature
        │   └── phase6-parameterized-matchers.feature
        └── expected/
            ├── phase5/create-book-response.json
            └── phase6/create-book-response.json
```

---

## JUnit 4 — The Test Runner

Cucumber needs a test runner to execute feature files.
This project uses **JUnit 4** via the `cucumber-junit` adapter.

```xml
<!-- pom.xml -->
<dependency>
    <groupId>io.cucumber</groupId>
    <artifactId>cucumber-junit</artifactId>         <!-- the adapter -->
    <version>7.15.0</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>junit</groupId>
    <artifactId>junit</artifactId>                  <!-- JUnit 4 itself -->
    <version>4.13.2</version>
    <scope>test</scope>
</dependency>
```

`cucumber-junit` is an adapter that makes Cucumber scenarios appear to Maven
as regular JUnit tests — Maven's `surefire` plugin finds and runs them via
the `CucumberTestRunner` class.

---

## Why JUnit 4 (Not JUnit 5)?

| | JUnit 4 (`cucumber-junit`) | JUnit 5 (`cucumber-junit-platform-engine`) |
|---|---|---|
| Runner syntax | `@RunWith(Cucumber.class)` | `@Suite` + `@SelectClasspathResource` |
| Config | `@CucumberOptions(...)` on class | `@ConfigurationParameter(key=..., value=...)` |
| Complexity | Simple, single annotation | More annotations, needs platform engine |
| Industry use | Very common in enterprise | Growing adoption |
| BOOST project | ✅ Uses JUnit 4 style | — |

**We use JUnit 4 because:**
- It is simpler to understand as a learner
- It is what the BOOST project uses
- `@RunWith(Cucumber.class)` + `@CucumberOptions` is one annotation on one class

---

## CucumberTestRunner — Explained Line by Line

```java
@RunWith(Cucumber.class)          // ← (1)
@CucumberOptions(                 // ← (2)
    features = "src/test/resources/features",   // ← (3)
    glue     = "com.example.librarytests",       // ← (4)
    plugin   = {
        "pretty",                               // ← (5)
        "html:target/cucumber-report.html"      // ← (6)
    },
    tags     = "not @wip"                       // ← (7)
)
public class CucumberTestRunner {}
```

**(1) `@RunWith(Cucumber.class)`**  
Tells JUnit 4: "don't run this class as a normal test class — delegate everything
to the Cucumber runner." Maven's surefire plugin sees this class as a JUnit test
and executes it; Cucumber then takes over and discovers/runs feature files.

**(2) `@CucumberOptions`**  
Configuration annotation — all options for the Cucumber run go here.

**(3) `features = "src/test/resources/features"`**  
Path to the folder (or file) containing `.feature` files.  
Cucumber scans this location recursively for all `.feature` files.

**(4) `glue = "com.example.librarytests"`**  
The Java package Cucumber scans for step definitions, hooks, and type registries.  
"Glue" = the code that glues Gherkin sentences to Java methods.  
Cucumber scans this package AND all sub-packages recursively.  
This is how it finds `CommonSteps`, `Phase1Steps`, `Hooks`, etc. automatically.

**(5) `"pretty"`**  
A built-in Cucumber formatter that prints coloured, human-readable output to the
console — you see each step pass (green) or fail (red).

**(6) `"html:target/cucumber-report.html"`**  
Saves a complete HTML report to `target/cucumber-report.html` after the run.
Open it in a browser to see all scenarios with pass/fail status, step details,
and any failure messages.

**(7) `tags = "not @wip"`**  
Default tag filter applied on every run.  
Scenarios tagged `@wip` (Work in Progress) are skipped.  
This prevents accidentally running incomplete tests in CI.  
→ Can be overridden at runtime — see [Running Tests with Tag Filters](#running-tests-with-tag-filters).

---

## Gherkin — Feature Files Explained

Gherkin is the plain-English language used in `.feature` files.

```gherkin
@phase1                               ← TAG: marks this entire scenario for filtering

Feature: Phase 1 - Basic JSON Assertion  ← FEATURE: one per file, describes the area
  # Comments start with #

  Scenario: Compare a complete book   ← SCENARIO: one test case
    When I request the book with id "11111..."   ← WHEN: the action (API call)
    Then the response status should be 200        ← THEN: assertions
    And the response should exactly match:        ← AND: more assertions
      """                                         ← DOCSTRING: multi-line argument
      { "title": "The Great Gatsby" }
      """
```

### The Given / When / Then pattern

| Keyword | Purpose | Example |
|---|---|---|
| `Given` | Sets up preconditions / state | "Given I am logged in as admin" |
| `When` | Performs the action being tested | "When I call GET /api/books/1" |
| `Then` | Verifies the outcome | "Then the response status is 200" |
| `And` | Continuation of the previous step type | "And the body matches the expected JSON" |

### Docstrings (`"""`)

A triple-quoted block passes a multi-line string to the step definition.
This is how we pass expected JSON inline in the feature file (Phases 1–4).

```gherkin
And the response should exactly match:
  """
  {
    "title": "The Great Gatsby",
    "rating": 4.2
  }
  """
```

The step definition receives this as a `String` parameter:
```java
@Then("the response should exactly match:")
public void exactMatch(String expectedJson) {
    assertThatJson(state.lastResponseBody).isEqualTo(expectedJson);
}
```

### Tags

A tag starts with `@`. They can be placed on a `Feature` or a `Scenario`.
Tags placed on a `Feature` apply to ALL scenarios in that file.

```gherkin
@phase1                        ← applies to this scenario only
Scenario: Compare a book ...

@phase5 @smoke                 ← multiple tags on one scenario
Scenario: Validate with custom matcher ...
```

---

## Step Definitions — Connecting Gherkin to Java

A step definition class is a plain Java class with methods annotated with
`@Given`, `@When`, `@Then`, `@And`, `@But`.

```java
public class CommonSteps {

    @When("I request the book with id {string}")   ← Cucumber expression
    public void requestBookById(String id) {        ← {string} maps to String param
        // ... REST Assured call
    }
}
```

### Cucumber Expressions

`{string}` is a Cucumber Expression type that:
- Matches a **quoted** value in the Gherkin step: `"11111111-..."`
- Strips the quotes
- Passes it as a `String` parameter

Other built-in types:
| Expression | Matches | Java type |
|---|---|---|
| `{string}` | `"quoted text"` | `String` |
| `{int}` | `200`, `404` | `int` |
| `{double}` | `4.2`, `3.14` | `double` |
| `{word}` | `singleWord` (no spaces) | `String` |

### Regex alternatives

You can also use full regex patterns:
```java
@When("^I request the book with id \"([^\"]*)\"$")
public void requestBookById(String id) { ... }
```

Cucumber Expressions (e.g. `{string}`) are preferred — they are cleaner and easier to read.

---

## Tags — Organising and Filtering Scenarios

Tags serve two purposes:

### 1. Documentation / categorisation

```gherkin
@phase5 @smoke @regression
Scenario: Use custom matchers ...
```

### 2. Runtime filtering

You can tell Cucumber: "only run scenarios that have this tag."

Tag expressions use `and`, `or`, `not`:

| Expression | Meaning |
|---|---|
| `@phase1` | only phase 1 scenarios |
| `@phase1 or @phase2` | phase 1 OR phase 2 |
| `@smoke and @phase5` | must have BOTH tags |
| `not @wip` | anything NOT tagged @wip |
| `(@phase1 or @phase2) and not @wip` | combined |

---

## Running Tests with Tag Filters

### `mvn test -Dcucumber.filter.tags="@phase1"` — Explained

```
mvn test
│
├── Runs the Maven `test` lifecycle phase
│   → compiles test sources
│   → runs CucumberTestRunner via maven-surefire-plugin
│
-Dcucumber.filter.tags="@phase1"
│
├── -D  sets a Java system property at runtime
│       (same as System.setProperty("cucumber.filter.tags", "@phase1"))
│
└── cucumber.filter.tags
        A Cucumber system property that OVERRIDES the `tags` value
        in @CucumberOptions at runtime.
        
        @CucumberOptions(tags = "not @wip")   ← compile-time default
        -Dcucumber.filter.tags="@phase1"       ← runtime OVERRIDE
        
        Result: only @phase1 scenarios run.
```

### Important: JUnit 4 vs JUnit 5 tag flags

| Approach | Property name |
|---|---|
| `cucumber-junit` (JUnit 4) — **this project** | `-Dcucumber.filter.tags="@phase1"` |
| `cucumber-junit-platform-engine` (JUnit 5) | `-Dcucumber.filter.tags="@phase1"` (same) |
| BOOST project (their pom uses argLine) | `-DcucumberTags="@phase1"` |

The BOOST project has a custom pom.xml setup that passes the tag through a JVM
argLine, so it uses `-DcucumberTags=`. Our project uses the standard
`cucumber.filter.tags` system property.

### Common run commands

```bash
# Run everything (except @wip)
mvn test

# Run one phase
mvn test -Dcucumber.filter.tags="@phase1"
mvn test -Dcucumber.filter.tags="@phase6"

# Run multiple phases
mvn test -Dcucumber.filter.tags="@phase1 or @phase2"

# Skip a phase
mvn test -Dcucumber.filter.tags="not @phase6"

# Run a specific scenario by name (partial match not supported — use tags)
# Best practice: tag the scenario @focus during development
mvn test -Dcucumber.filter.tags="@focus"
```

---

## cucumber.properties — What It Is and When It's Used

**File location:** `src/test/resources/cucumber.properties`

**When is it loaded?**  
Automatically by Cucumber at startup, when it is found on the Java classpath.
Since `src/test/resources` is on the test classpath, this file is always available
when running `mvn test`.

**Purpose:**  
Provides default runtime configuration for Cucumber — an alternative to hardcoding
everything in `@CucumberOptions`.

**This project's file:**
```properties
cucumber.publish.quiet=true
```

This single line suppresses the following banner that Cucumber 7 prints after every run:

```
┌──────────────────────────────────────────────────────────────────────────┐
│ Share your Cucumber Report with your team at https://reports.cucumber.io │
│                                                                          │
│ Command line option:  --publish                                          │
│ Environment variable: CUCUMBER_PUBLISH_ENABLED=true                      │
│ ...                                                                      │
└──────────────────────────────────────────────────────────────────────────┘
```

**Other useful `cucumber.properties` settings:**

```properties
# Suppress the publish banner (what we use)
cucumber.publish.quiet=true

# Set a default tag filter (overridden by -Dcucumber.filter.tags at runtime)
cucumber.filter.tags=not @wip

# Change the features directory
cucumber.features=src/test/resources/features

# Change the glue packages (comma-separated)
cucumber.glue=com.example.librarytests,com.example.other

# Add plugins
cucumber.plugin=pretty,html:target/report.html

# Set object factory (for DI frameworks — we use picocontainer)
cucumber.object-factory=io.cucumber.picocontainer.PicoFactory
```

**Priority order** (highest wins):
```
1. Java system property  (-Dcucumber.filter.tags="@phase1")     ← highest
2. @CucumberOptions annotation  (tags = "not @wip")
3. cucumber.properties file  (cucumber.filter.tags=not @wip)    ← lowest
```

---

## Hooks — @Before and @After

Hooks are methods that run automatically around scenarios.

```java
public class Hooks {

    private final ScenarioState state;

    public Hooks(ScenarioState state) {          // Picocontainer injects this
        this.state = state;
    }

    @Before                                      // runs BEFORE each scenario
    public void resetStateBeforeEachScenario() {
        state.lastStatusCode   = 0;
        state.lastResponseBody = null;
        state.lastUserId       = null;
        TestContext.clear();
    }
}
```

### Available hook annotations

| Annotation | When it runs |
|---|---|
| `@Before` | Before EACH scenario (not before the whole suite) |
| `@After` | After EACH scenario |
| `@BeforeAll` | Once before all scenarios in the suite (Cucumber 6+) |
| `@AfterAll` | Once after all scenarios in the suite |

### `@Before` vs JUnit's `@BeforeEach`

| | Cucumber `@Before` | JUnit `@BeforeEach` |
|---|---|---|
| Package | `io.cucumber.java.Before` | `org.junit.jupiter.api.BeforeEach` |
| Scope | One Cucumber scenario | One JUnit test method |
| DI | Picocontainer injects constructor params | No DI |

**Important:** Always import `io.cucumber.java.Before`, NOT `org.junit.Before`.
Both exist in the classpath — the wrong one will silently not work as a Cucumber hook.

### Tagged hooks

You can restrict a hook to only run for scenarios with a specific tag:

```java
@Before("@requiresAuth")
public void loginBeforeAuthScenarios() {
    // only runs before scenarios tagged @requiresAuth
}
```

---

## Picocontainer — Sharing State Between Step Defs

Cucumber creates a **fresh instance** of each step definition class for every scenario.
If you need to share state between two step def classes in the same scenario
(e.g., `CommonSteps` makes the HTTP call and stores the response, `Phase1Steps`
reads the response for assertion), you need dependency injection.

This project uses **Picocontainer** — the simplest DI option for Cucumber.

```xml
<!-- pom.xml -->
<dependency>
    <groupId>io.cucumber</groupId>
    <artifactId>cucumber-picocontainer</artifactId>
    <version>7.15.0</version>
    <scope>test</scope>
</dependency>
```

### How it works

1. Create a plain Java class (no annotations) — this is the "shared state" object:

```java
// ScenarioState.java — plain POJO
public class ScenarioState {
    public int lastStatusCode;
    public String lastResponseBody;
    public String lastUserId;
}
```

2. Declare it as a constructor parameter in EVERY step def class that needs it:

```java
public class CommonSteps {
    private final ScenarioState state;
    
    public CommonSteps(ScenarioState state) {  // ← Picocontainer injects this
        this.state = state;
    }
    
    @When("I request the book with id {string}")
    public void requestBookById(String id) {
        Response r = given().get("/api/books/" + id);
        state.lastResponseBody = r.asString();  // ← stored here
    }
}

public class Phase1Steps {
    private final ScenarioState state;
    
    public Phase1Steps(ScenarioState state) {  // ← same instance injected
        this.state = state;
    }
    
    @Then("the response should exactly match:")
    public void exactMatch(String expectedJson) {
        assertThatJson(state.lastResponseBody)  // ← read from same state object
            .isEqualTo(expectedJson);
    }
}
```

Picocontainer creates **one `ScenarioState` instance per scenario** and injects
the SAME instance into all step def classes that declare it.

### Why not static fields?

Static fields persist across scenarios, causing test pollution.
Picocontainer's per-scenario lifecycle is clean and reliable.

---

## How a Test Run Flows — End to End

```
mvn test -Dcucumber.filter.tags="@phase1"
│
├── Maven surefire plugin finds CucumberTestRunner.class
│
├── JUnit 4 runs it with @RunWith(Cucumber.class)
│
├── Cucumber reads:
│   ├── @CucumberOptions.features  → scans for .feature files
│   ├── @CucumberOptions.glue      → scans for step def classes
│   ├── cucumber.properties        → loads runtime config
│   └── -Dcucumber.filter.tags     → applies tag filter (overrides @CucumberOptions.tags)
│
├── For each matching Scenario:
│   │
│   ├── Picocontainer creates fresh instances of:
│   │   ├── ScenarioState  (shared state object)
│   │   ├── Hooks          (receives ScenarioState)
│   │   ├── CommonSteps    (receives ScenarioState)
│   │   └── Phase1Steps    (receives ScenarioState)
│   │
│   ├── @Before hook runs  → state.lastResponseBody = null, TestContext.clear()
│   │
│   ├── Steps execute in order:
│   │   ├── "When I request the book..."  → CommonSteps.requestBookById()
│   │   │       → REST Assured GET /api/books/11111...
│   │   │       → state.lastResponseBody = "{\"id\":\"11111...\", ...}"
│   │   │
│   │   ├── "Then the response status should be 200"  → Phase1Steps.verifyResponseStatus()
│   │   │       → assertThat(state.lastStatusCode).isEqualTo(200)
│   │   │
│   │   └── "And the response should exactly match:"  → Phase1Steps.exactMatch()
│   │           → assertThatJson(state.lastResponseBody).isEqualTo(expectedJson)
│   │               ↓ PASS or FAIL
│   │
│   └── @After hook runs  (if defined)
│
├── Results collected → HTML report written to target/cucumber-report.html
│
└── Build SUCCESS / FAILURE reported to Maven
```

---

## BOOST Connection

| This project | BOOST (`boost-system-test`) |
|---|---|
| `CucumberTestRunner.java` | `CustomCucumberRunner` (custom JUnit 4 runner) |
| `cucumber.properties` | `cucumber.properties` in each module |
| `@CucumberOptions(glue = ...)` | Configured in pom.xml argLine |
| `-Dcucumber.filter.tags` | `-DcucumberTags` (BOOST custom system property) |
| `ScenarioState` (Picocontainer) | `TestSessionService` / `TestRequestService` (Spring) |
| `Hooks.java` | `CucumberCommonHooks`, `CucumberTestCaptureStartTimeHooks` |
| `ResourceLoader.load(file)` | `TestResourceService.loadFileFromSpecificFolder()` |
| Tag `@phase1` | Tags like `@Formal`, `@studypod`, `@UTSTEST-7533` |
| `@wip` | `@WIP` |

BOOST uses Spring for DI (instead of Picocontainer) and has a more complex
hook/context infrastructure — but the fundamental flow is identical:  
feature file → step def → HTTP call → store response → JSONUnit assertion.

