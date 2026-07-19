package com.example.librarytests.steps;

import com.example.librarytests.ScenarioState;
import com.example.librarytests.util.TestContext;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

/**
 * HTTP call steps shared across all phases.
 *
 * Picocontainer injects the same ScenarioState instance that other phase step
 * definition classes receive — this is how the response body flows from here
 * to the assertion steps in PhaseXSteps classes.
 */
public class CommonSteps {

    private static final String BASE_URL = "http://localhost:8080";

    private final ScenarioState state;

    public CommonSteps(ScenarioState state) {
        this.state = state;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    // ── GET /api/books/{id} ───────────────────────────────────────────────────

    @When("I request the book with id {string}")
    public void requestBookById(String id) {
        Response response = given()
                .baseUri(BASE_URL)
                .when()
                .get("/api/books/" + id);

        state.lastStatusCode   = response.statusCode();
        state.lastResponseBody = response.asString();
    }

    // ── GET /api/books ────────────────────────────────────────────────────────

    @When("I request all books")
    public void requestAllBooks() {
        Response response = given()
                .baseUri(BASE_URL)
                .when()
                .get("/api/books");

        state.lastStatusCode   = response.statusCode();
        state.lastResponseBody = response.asString();
    }

    // ── POST /api/books (without user header) ─────────────────────────────────

    @When("I create a book with title {string} by author {string}")
    public void createBook(String title, String authorName) {
        createBookInternal(title, authorName, "ANONYMOUS_USER");
    }

    // ── POST /api/books (with user header — Phase 6) ──────────────────────────

    /**
     * Creates a book AND stores the userId in TestContext under "CREATED_BY_USER".
     *
     * The expected JSON template for Phase 6 contains:
     *   "createdBy": "${json-unit.matches:contextValueMatcher}CREATED_BY_USER"
     *
     * ContextValueMatcher.setParameter("CREATED_BY_USER") will read back this
     * value and compare it to the actual "createdBy" in the response.
     *
     * This mirrors the BOOST pattern where the test stores a user's real UUID in
     * a context map, then the expected JSON references it via dynamicValueMatcher.
     */
    @When("I create a book with title {string} by author {string} as user {string}")
    public void createBookAsUser(String title, String authorName, String userId) {
        // ← KEY step: store BEFORE the request so ContextValueMatcher can read it later.
        // Both values are stored so the multi-key scenario (Phase 6 Scenario 3) can use
        // contextValueMatcher with TWO different parameter keys in the same expected JSON.
        TestContext.set("CREATED_BY_USER", userId);
        TestContext.set("EXPECTED_TITLE",  title);   // ← stored for multi-key demo
        state.lastUserId = userId;
        createBookInternal(title, authorName, userId);
    }

    // ── shared helper ─────────────────────────────────────────────────────────

    private void createBookInternal(String title, String authorName, String userId) {
        String requestBody = """
                {
                  "title": "%s",
                  "authorName": "%s",
                  "genres": ["Fiction", "Adventure"],
                  "publishedAt": "2023-06-01T00:00:00Z",
                  "rating": 4.5
                }
                """.formatted(title, authorName);

        Response response = given()
                .baseUri(BASE_URL)
                .contentType("application/json")
                .header("X-User-Id", userId)
                .body(requestBody)
                .when()
                .post("/api/books");

        state.lastStatusCode   = response.statusCode();
        state.lastResponseBody = response.asString();
    }
}

