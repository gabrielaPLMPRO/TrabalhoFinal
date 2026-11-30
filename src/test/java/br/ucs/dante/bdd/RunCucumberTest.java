package br.ucs.dante.bdd;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = "cucumber.glue", value = "br.ucs.dante.bdd")
@ConfigurationParameter(key = "cucumber.filter.tags", value = "@automatizado")
@ConfigurationParameter(key = "cucumber.plugin", value =
    "pretty,html:target/bdd/cucumber.html,json:target/bdd/cucumber.json,junit:target/bdd/cucumber.xml")
@ConfigurationParameter(key = "cucumber.junit-platform.naming-strategy", value = "long")
public class RunCucumberTest {
}
