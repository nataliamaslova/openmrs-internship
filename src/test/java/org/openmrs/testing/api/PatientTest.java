package org.openmrs.testing.api;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;

import java.util.List;

import static io.restassured.RestAssured.given;

public class PatientTest extends BaseApiTest {
    @Test
    public void createAndValidateNewPatientTest() {
        // 1. Get identifiersource UUID: retrieve the first uuid from list
        // GET http://localhost/openmrs/ws/rest/v1/idgen/identifiersource?v=full
        Response response =
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                        .param("v", "full")
                        .when()
                        .get("/idgen/identifiersource")
                        .then()
                        .statusCode(HttpStatus.SC_OK)
                        .extract()
                        .response();

        String identifiersourceUUID = response.jsonPath().getString("results[0].uuid");

        softly.assertThat(identifiersourceUUID).isNotBlank();

        // 2. Get identifier from POST
        // Apply uuid from previous Get between identifiersource and identifier
        // POST http://localhost/openmrs/ws/rest/v1/idgen/identifiersource/8549f706-7e85-4c1d-9424-217d50a2988b/identifier
        Response responsePost =
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                        .body("{}")
                        .when()
                        .post("/idgen/identifiersource/" + identifiersourceUUID + "/identifier")
                        .then()
                        .statusCode(HttpStatus.SC_CREATED)
                        .extract()
                        .response();

        String identifier = responsePost.jsonPath().getString("identifier");

        softly.assertThat(identifier).isNotBlank();

        // 3. Get patientidentifiertype UUID: retrieve "OpenMRS ID" uuid
        // GET http://localhost/openmrs/ws/rest/v1/patientidentifiertype?v=default
        Response responseGet2 =
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                        .param("v", "default")
                        .when()
                        .get("patientidentifiertype")
                        .then()
                        .statusCode(HttpStatus.SC_OK)
                        .extract()
                        .response();

        String identifierTypeUUID = responseGet2.jsonPath().getString("results[0].uuid");

        softly.assertThat(identifierTypeUUID).isNotBlank();

        // 4. Get location UUID: retrieve any location uuid from list, e.g. "Community Outreach" uuid
        // GET http://localhost/openmrs/ws/rest/v1/location?v=default
        Response responseGet3 =
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                        .param("v", "default")
                        .when()
                        .get("location")
                        .then()
                        .statusCode(HttpStatus.SC_OK)
                        .extract()
                        .response();

        String locationUUID = responseGet3.jsonPath().getString("results[0].uuid");

        softly.assertThat(locationUUID).isNotBlank();

        // 5. Create Patient: authorized user can create patient
        // POST http://localhost/openmrs/ws/rest/v1/patient
        PatientRequest patient = PatientRequest.builder()
                .identifiers(List.of(
                        IdentifierRequest.builder()
                                .identifier(identifier)
                                .identifierType(identifierTypeUUID)
                                .location(locationUUID)
                                .preferred(true)
                                .build()
                ))
                .person(PersonRequest.builder()
                        .gender("F")
                        .age(46)
                        .birthdate("1979-01-01T00:00:00.000+0100")
                        .birthdateEstimated(false)
                        .dead(false)
                        .deathDate(null)
                        .causeOfDeath(null)
                        .names(List.of(
                                NameRequest.builder()
                                        .givenName("Kelly")
                                        .familyName("Layson")
                                        .build()
                        ))
                        .addresses(List.of(
                                Address.builder()
                                        .address1("32, Park Lane")
                                        .cityVillage("Vancouver")
                                        .country("Canada")
                                        .postalCode("38019")
                                        .build()
                        ))
                        .build()
                )
                .build();

        PatientResponse actualPatient = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                .body(patient)
                .when()
                .post("/patient")
                .then()
                .statusCode(HttpStatus.SC_CREATED)
                .extract()
                .as(PatientResponse.class);

        softly.assertThat(actualPatient.getPerson().getPreferredName().getDisplay())
                .contains(patient.getPerson().getNames().getFirst().getGivenName());

        // 6. Verify created patient by name
        // GET http://localhost/openmrs/ws/rest/v1/patient?q=Genry
        String name = actualPatient.getPerson().getDisplay();
        Response responseGet4 =
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                        .param("q", name)
                        .when()
                        .get("/patient")
                        .then()
                        .statusCode(HttpStatus.SC_OK)
                        .extract()
                        .response();

        String displayName = responseGet4.jsonPath().getString("results[0].display");

        softly.assertThat(displayName).contains(name);

        // 7. Verify created patient by uuid
        // GET http://localhost/openmrs/ws/rest/v1/patient/0304c555-76b6-49a8-a7b2-d9afff546d69
        PatientResponse responseGet5 =
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
                        .when()
                        .get("/patient" + "/" + actualPatient.getUuid())
                        .then()
                        .statusCode(HttpStatus.SC_OK)
                        .extract()
                        .as(PatientResponse.class);

        softly.assertThat(responseGet5.getUuid()).isEqualTo(actualPatient.getUuid());

    }
}