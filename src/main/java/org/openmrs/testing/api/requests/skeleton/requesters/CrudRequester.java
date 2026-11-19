package org.openmrs.testing.api.requests.skeleton.requesters;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;
import org.openmrs.testing.api.requests.skeleton.interfaces.CrudEndpointInterface;

import java.util.Map;

public class CrudRequester extends HttpRequest implements CrudEndpointInterface {

    public CrudRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse create(Object model) {
        return newRequest()
                .body(model)
                .when()
                .post(endpoint.getUrl())
                .then()
                .spec(responseSpecification);
    }

    @Override
    public ValidatableResponse get(String uuid) {
        return get(uuid, Map.of());
    }

    @Override
    public ValidatableResponse get(String uuid, Map<String, ?> queryParameters) {
        return newRequest()
                .pathParam("uuid", uuid)
                .queryParams(queryParameters)
                .when()
                .get(endpoint.getUrl() + "/{uuid}")
                .then()
                .spec(responseSpecification);
    }

    @Override
    public ValidatableResponse update(String uuid, Object model) {
        return newRequest()
                .pathParam("uuid", uuid)
                .body(model)
                .when()
                .post(endpoint.getUrl() + "/{uuid}")
                .then()
                .spec(responseSpecification);
    }

    @Override
    public ValidatableResponse delete(String uuid) {
        return delete(uuid, Map.of());
    }

    @Override
    public ValidatableResponse delete(String uuid, Map<String, ?> queryParameters) {
        return newRequest()
                .pathParam("uuid", uuid)
                .queryParams(queryParameters)
                .when()
                .delete(endpoint.getUrl() + "/{uuid}")
                .then()
                .spec(responseSpecification);
    }
}
