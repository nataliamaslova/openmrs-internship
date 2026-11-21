package org.openmrs.testing.api;

import io.restassured.RestAssured;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import org.apache.http.HttpStatus;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.openmrs.testing.config.Config;

import static io.restassured.RestAssured.given;

public class BaseApiTest {
    protected SoftAssertions softly;

    @BeforeAll
    public static void setupApiTests() {
        RestAssured.filters(new RequestLoggingFilter(), new ResponseLoggingFilter());
        RestAssured.baseURI = Config.getProperty("host") + Config.getProperty("apiVersion"); // "http://localhost:80/openmrs/ws/rest/v1/";

        // Get BASIC authentication
        // GET http://localhost/openmrs/ws/rest/v1/session
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .when()
                .get("/session")
                .then()
                .statusCode(HttpStatus.SC_OK);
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
