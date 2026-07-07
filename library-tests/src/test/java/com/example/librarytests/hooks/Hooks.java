package com.example.librarytests.hooks;

import com.example.librarytests.ScenarioState;
import com.example.librarytests.util.TestContext;
import io.cucumber.java.Before;

/**
 * Cucumber lifecycle hooks.
 *
 * @Before runs once per scenario, before any step.
 * It resets both ScenarioState (HTTP response holder) and TestContext (dynamic value store)
 * so that no state leaks between scenarios.
 */
public class Hooks {

    private final ScenarioState state;

    /** Picocontainer injects the shared ScenarioState. */
    public Hooks(ScenarioState state) {
        this.state = state;
    }

    @Before
    public void resetStateBeforeEachScenario() {
        state.lastStatusCode   = 0;
        state.lastResponseBody = null;
        state.lastUserId       = null;
        TestContext.clear();
    }
}

