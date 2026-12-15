package tn.tp.bibliotheque.loan_service.bdd;

import org.junit.platform.suite.api.*;

@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(
        key = "cucumber.glue",
        value = "tn.tp.bibliotheque.loan_service.bdd"
)
@ConfigurationParameter(
        key = "cucumber.plugin",
        value = "pretty,html:target/cucumber-report.html"
)
public class CucumberTest {
}