package org.openmrs.testing.api.requests;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.models.patient_request.PatientRequest;

import static io.restassured.RestAssured.given;

public class AdminCreatePatientRequest extends Request<PatientRequest> {
    public AdminCreatePatientRequest(RequestSpecification requestSpecification, ResponseSpecification responseSpecification) {
        super(requestSpecification, responseSpecification);
    }

    @Override
    public ValidatableResponse post(PatientRequest model) {
        return given()
                .spec(requestSpecification)
                .body(model)
                .when()
                .post("/patient")
                .then()
                .assertThat()
                .spec(responseSpecification);
    }

}
