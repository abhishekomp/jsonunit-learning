package com.example.librarytests;

/**
 * Shared mutable state for a single Cucumber scenario.
 *
 * Cucumber (with Picocontainer) creates one instance of this class per scenario
 * and injects it into every step-definition class that declares it as a constructor
 * parameter.  This gives all step defs access to the same state without using
 * static fields.
 *
 * Analogous to the TestContext / TestRequestService pattern in the BOOST project.
 */
public class ScenarioState {

    /** HTTP status code of the last API call. */
    public int lastStatusCode;

    /** Raw JSON body string of the last API response. */
    public String lastResponseBody;

    /**
     * The user ID sent in the X-User-Id header of the last POST call.
     * Stored here so that Phase 6 step defs can store it in TestContext
     * before constructing the JSON assertion.
     */
    public String lastUserId;
}

