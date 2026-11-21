package org.openmrs.testing.api.steps;

import io.restassured.specification.RequestSpecification;
import org.apache.http.HttpStatus;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public final class PatientIdentifierSteps {

    private PatientIdentifierSteps() {
    }

    public static IdentifierRequest preparePatientIdentifier(RequestSpecification requestSpec) {
        String sourceUuid = getUuid(
                requestSpec, "/idgen/identifiersource", "full", "results[0].uuid");

        String identifier = given()
                .spec(requestSpec)
                .body("{}")
                .post("/idgen/identifiersource/{sourceUuid}/identifier", sourceUuid)
                .then()
                .statusCode(HttpStatus.SC_CREATED)
                .extract()
                .path("identifier");

        assertThat(identifier).as("Generated patient identifier").isNotBlank();

        String identifierTypeUuid = getUuid(
                requestSpec, "/patientidentifiertype", "default",
                "results.find { it.display == 'OpenMRS ID' }?.uuid");

        String locationUuid = getUuid(
                requestSpec, "/location", "default", "results[0].uuid");

        return IdentifierRequest.builder()
                .identifier(identifier)
                .identifierType(identifierTypeUuid)
                .location(locationUuid)
                .preferred(true)
                .build();
    }

    private static String getUuid(
            RequestSpecification requestSpec, String endpoint, String view, String uuidPath) {
        String uuid = given()
                .spec(requestSpec)
                .queryParam("v", view)
                .get(endpoint)
                .then()
                .statusCode(HttpStatus.SC_OK)
                .extract()
                .path(uuidPath);

        assertThat(uuid).as("UUID from %s at %s", endpoint, uuidPath).isNotBlank();
        return uuid;
    }
}