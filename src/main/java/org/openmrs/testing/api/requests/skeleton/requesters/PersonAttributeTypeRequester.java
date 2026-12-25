package org.openmrs.testing.api.requests.skeleton.requesters;

import org.openmrs.testing.api.requests.skeleton.HttpRequest;

import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

import org.openmrs.testing.api.models.patient_response.PersonAttributeTypesResponse;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.common.helpers.StepLogger;


import static io.restassured.RestAssured.given;

public class PersonAttributeTypeRequester extends HttpRequest {

    public PersonAttributeTypeRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    public PersonAttributeTypesResponse getAll() {
        return StepLogger.log("GET request to " + endpoint.getUrl(), () -> {
            String url = endpoint.getUrl();

            return given()
                    .spec(requestSpecification)
                    .get(url)
                    .then()
                    .spec(responseSpecification)
                    .extract().as(PersonAttributeTypesResponse.class);
        });
    }
}
