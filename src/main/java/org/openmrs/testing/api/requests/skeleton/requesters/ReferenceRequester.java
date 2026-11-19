package org.openmrs.testing.api.requests.skeleton.requesters;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;
import org.openmrs.testing.api.requests.skeleton.interfaces.ReferenceEndpointInterface;

import java.util.Map;

public class ReferenceRequester extends HttpRequest implements ReferenceEndpointInterface {

    public ReferenceRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse read() {
        return read(Map.of(), Map.of());
    }

    @Override
    public ValidatableResponse read(Map<String, ?> queryParameters) {
        return read(Map.of(), queryParameters);
    }

    @Override
    public ValidatableResponse read(
            Map<String, ?> pathParameters,
            Map<String, ?> queryParameters
    ) {
        return newRequest()
                .pathParams(pathParameters)
                .queryParams(queryParameters)
                .when()
                .get(endpoint.getUrl())
                .then()
                .spec(responseSpecification);
    }
}
