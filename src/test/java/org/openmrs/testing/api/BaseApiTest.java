package org.openmrs.testing.api;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.openmrs.testing.api.specs.RequestSpecs;
import org.openmrs.testing.api.specs.ResponseSpecs;

import static io.restassured.RestAssured.given;

public class BaseApiTest {
    protected SoftAssertions softly;

    @BeforeAll
    public static void setupApiTests() {
        // Get BASIC authentication
        // GET http://localhost/openmrs/ws/rest/v1/session
        given()
                .spec(RequestSpecs.unauthSpec())
                .when()
                .get("/session")
                .then()
                .spec(ResponseSpecs.requestReturnsOk());
    }

    @BeforeEach
    public void beforeTest() {
        softly = new SoftAssertions();
    }

    @AfterEach
    public void afterTest() {
        softly.assertAll();
    }

}
