package org.openmrs.testing.api.requests.skeleton.requesters;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;
import org.openmrs.testing.api.requests.skeleton.interfaces.ActionEndpointInterface;

import java.util.Map;

public class ActionRequester extends HttpRequest implements ActionEndpointInterface {

    public ActionRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse execute(Map<String, ?> pathParameters, Object model) {
        return newRequest()
                .pathParams(pathParameters)
                .body(model)
                .when()
                .post(endpoint.getUrl())
                .then()
                .spec(responseSpecification);
    }
}
