package org.openmrs.testing.api.requests.requesters;

import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.requests.enums.Endpoint;
import org.openmrs.testing.api.requests.enums.PatientEndpoint;

public abstract class HttpRequest {

    protected RequestSpecification requestSpecification;
    protected Endpoint endpoint;
    protected ResponseSpecification responseSpecification;

    public HttpRequest(RequestSpecification requestSpecification, PatientEndpoint patientEndpoint, ResponseSpecification responseSpecification) {
        this.requestSpecification = requestSpecification;
        this.endpoint = patientEndpoint;
        this.responseSpecification = responseSpecification;
    }
}
