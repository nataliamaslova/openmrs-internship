package org.openmrs.testing.api.requests.skeleton.requesters;

import org.openmrs.testing.api.requests.skeleton.HttpRequest;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.interfaces.CrudEndpointInterface;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.Map;

import static io.restassured.RestAssured.given;

public class CrudRequester extends HttpRequest implements CrudEndpointInterface {

    public CrudRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse create(BaseModel model) {
        return StepLogger.log("POST request to " + endpoint.getUrl(), () -> {
            return given()
                    .spec(requestSpecification)
                    .body(model)
                    .when()
                    .post(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }

    @Override
    public ValidatableResponse get(String uuid) {
        return StepLogger.log("GET request to " + endpoint.getUrl(), () -> {
            return get(uuid, Map.of());
        });
    }

    @Override
    public ValidatableResponse get(String uuid, Map<String, ?> queryParameters) {
        return StepLogger.log("GET request with query parameters to " + endpoint.getUrl(), () -> {
            return given()
                    .spec(requestSpecification)
                    .pathParam("uuid", uuid)
                    .queryParams(queryParameters)
                    .when()
                    .get(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }

    @Override
    public ValidatableResponse update(String uuid, BaseModel model) {
        return StepLogger.log("POST (UPDATE) request to " + endpoint.getUrl(), () -> {
            return given()
                    .spec(requestSpecification)
                    .pathParam("uuid", uuid)
                    .body(model)
                    .when()
                    .post(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }

    @Override
    public ValidatableResponse delete(String uuid) {
        return StepLogger.log("DELETE request to " + endpoint.getUrl(), () -> {
            return delete(uuid, Map.of());
        });
    }

    @Override
    public ValidatableResponse delete(String uuid, Map<String, ?> queryParameters) {
        return StepLogger.log("DELETE request with query parameters to " + endpoint.getUrl(), () -> {
            return given()
                    .spec(requestSpecification)
                    .pathParam("uuid", uuid)
                    .queryParams(queryParameters)
                    .when()
                    .delete(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }

    @Override
    public ValidatableResponse delete(Map<String, ?> queryParameters) {
        return StepLogger.log("DELETE request with query parameters to " + endpoint.getUrl(), () -> {
            return given()
                    .spec(requestSpecification)
                    .queryParams(queryParameters)
                    .when()
                    .delete(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }
}
