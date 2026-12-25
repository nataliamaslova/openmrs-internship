package org.openmrs.testing.api.requests.skeleton.requesters;

import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.interfaces.SearchEndpointInterface;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.Map;

import static io.restassured.RestAssured.given;

public class SearchRequester extends HttpRequest
        implements SearchEndpointInterface {

    public SearchRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse search(Map<String, ?> queryParameters) {
        return StepLogger.log("GET request to " + endpoint.getUrl(), () ->
                given()
                        .spec(requestSpecification)
                        .queryParams(queryParameters)
                        .when()
                        .get(endpoint.getUrl())
                        .then()
                        .spec(responseSpecification)
        );
    }

    @Override
    public ValidatableResponse search(BaseModel model) {
        return StepLogger.log("POST request to " + endpoint.getUrl(), () ->
                given()
                        .spec(requestSpecification)
                        .body(model)
                        .when()
                        .post(endpoint.getUrl())
                        .then()
                        .spec(responseSpecification)
        );
    }
}
