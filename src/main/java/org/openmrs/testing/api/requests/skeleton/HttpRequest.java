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
        this.requestSpecification = requestSpecification;
        this.endpoint = endpoint;
        this.responseSpecification = responseSpecification;
    }
}
