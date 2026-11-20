package org.openmrs.testing.api;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.openmrs.testing.api.specs.RequestSpecs;
import org.openmrs.testing.api.specs.ResponseSpecs;

import static io.restassured.RestAssured.given;

public class BaseApiTest {
    protected SoftAssertions softy;

    @BeforeAll
    public static void setupApiTests() {
//        RestAssured.filters(new RequestLoggingFilter(), new ResponseLoggingFilter());
//        RestAssured.baseURI = Config.getProperty("host") + Config.getProperty("apiVersion"); // "http://localhost:80/openmrs/ws/rest/v1/";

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
        softy = new SoftAssertions();
    }

    @AfterEach
    public void afterTest() {
        softy.assertAll();
    }

}
