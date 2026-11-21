package org.openmrs.testing.api.requests.requesters;

import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.apache.http.HttpStatus;
import org.openmrs.testing.api.models.patient_response.PersonAttributeTypesResponse;
import org.openmrs.testing.api.requests.enums.Endpoint;
import org.openmrs.testing.api.requests.enums.PatientEndpoint;

import static io.restassured.RestAssured.given;

public class PersonAttributeTypeRequester extends HttpRequest {

    public PersonAttributeTypeRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }
    public PersonAttributeTypesResponse getAll() {
        String url = endpoint.getUrl();

        return given()
                .spec(requestSpecification)
                .get(url)
                .then()
                .spec(responseSpecification)
                .extract().as(PersonAttributeTypesResponse.class);
    }
}
