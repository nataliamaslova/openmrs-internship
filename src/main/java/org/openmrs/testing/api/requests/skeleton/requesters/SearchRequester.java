package org.openmrs.testing.api.requests.skeleton.requesters;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;
import org.openmrs.testing.api.requests.skeleton.interfaces.SearchEndpointInterface;

import java.util.Map;

public class SearchRequester extends HttpRequest implements SearchEndpointInterface {

    public SearchRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse search(Map<String, ?> queryParameters) {
        return newRequest()
                .queryParams(queryParameters)
                .when()
                .get(endpoint.getUrl())
                .then()
                .spec(responseSpecification);
    }
}
