package org.openmrs.testing.api.requests.skeleton;

import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

import java.util.Objects;

import static io.restassured.RestAssured.given;

public abstract class HttpRequest {

    protected final RequestSpecification requestSpecification;
    protected final Endpoint endpoint;
    protected final ResponseSpecification responseSpecification;

    protected HttpRequest(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        this.requestSpecification = Objects.requireNonNull(requestSpecification, "requestSpecification");
        this.endpoint = Objects.requireNonNull(endpoint, "endpoint");
        this.responseSpecification = Objects.requireNonNull(responseSpecification, "responseSpecification");
    }

    protected RequestSpecification newRequest() {
        return given().spec(requestSpecification);
    }
}
