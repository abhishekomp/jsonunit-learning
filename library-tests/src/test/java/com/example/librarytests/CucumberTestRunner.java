package com.example.librarytests;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

/**
 * Entry point for the Cucumber test suite.
 *
 * To run all phases:
 *   mvn test
 *
 * To run a specific phase only (e.g., Phase 5):
 *   mvn test -Dcucumber.filter.tags="@phase5"
 */
@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue    = "com.example.librarytests",    // Cucumber scans this package (and sub-packages) for step defs + hooks
        plugin  = {
                "pretty",                          // coloured console output
                "html:target/cucumber-report.html" // HTML report after run
        },
        tags    = "not @wip"                       // skip scenarios tagged @wip
)
public class CucumberTestRunner {
    // No body required — Cucumber JUnit runner does all the work.
}

