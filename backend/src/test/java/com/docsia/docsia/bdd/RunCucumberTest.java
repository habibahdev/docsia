package com.docsia.docsia.bdd;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

/** Point d'entrée Cucumber : exécuté par Surefire (mvn test / mvn verify). */
@Suite
@IncludeEngines("cucumber")
@SelectPackages("features")
public class RunCucumberTest {}
