package org.openmrs.testing.api;

import io.restassured.specification.RequestSpecification;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openmrs.testing.api.specs.RequestSpecs;

public class BaseApiTest {
    protected SoftAssertions softy;
    protected RequestSpecification requestSpecification;

    @BeforeEach
    public void beforeTest() {
        softy = new SoftAssertions();
        requestSpecification = RequestSpecs.adminSpec();
    }

    @AfterEach
    public void afterTest() {
        softy.assertAll();
    }
}
