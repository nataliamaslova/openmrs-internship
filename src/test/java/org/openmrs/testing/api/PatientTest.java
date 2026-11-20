package org.openmrs.testing.api;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.Identifier;
import org.openmrs.testing.api.models.patient_request.Name;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.AdminCreatePatientRequest;
import org.openmrs.testing.api.specs.RequestSpecs;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.util.List;

import static io.restassured.RestAssured.given;

public class PatientTest extends BaseApiTest {
    @Test
    public void createAndValidateNewPatientTest() {
        // 1. Get identifiersource UUID: retrieve the first uuid from list
        // GET http://localhost/openmrs/ws/rest/v1/idgen/identifiersource?v=full
        Response response =
                given()
                        .spec(RequestSpecs.adminSpec())
//                        .param("v", "full")
                        .when()
                        .get("/idgen/identifiersource")
                        .then()
                        .spec(ResponseSpecs.requestReturnsOk())
                        .extract()
                        .response();

        String identifiersourceUUID = response.jsonPath().getString("results[0].uuid");

        softy.assertThat(identifiersourceUUID).isNotBlank();

        System.out.println("identifiersourceUUID: " + identifiersourceUUID);

        // 2. Get identifier from POST
        // Apply uuid from previous Get between identifiersource and identifier
        // POST http://localhost/openmrs/ws/rest/v1/idgen/identifiersource/8549f706-7e85-4c1d-9424-217d50a2988b/identifier
        Response responsePost =
                given()
                        .spec(RequestSpecs.adminSpec())
                        .body("{}")
                        .when()
                        .post("/idgen/identifiersource/" + identifiersourceUUID + "/identifier")
                        .then()
                        .spec(ResponseSpecs.entityWasCreated())
                        .extract()
                        .response();

        String identifier = responsePost.jsonPath().getString("identifier");

        softy.assertThat(identifier).isNotBlank();

        System.out.println("identifier: " + identifier);

        // 3. Get patientidentifiertype UUID: retrieve "OpenMRS ID" uuid
        // GET http://localhost/openmrs/ws/rest/v1/patientidentifiertype?v=default
        Response responseGet2 =
                given()
                        .spec(RequestSpecs.adminSpec())
                        .param("v", "default")
                        .when()
                        .get("patientidentifiertype")
                        .then()
                        .spec(ResponseSpecs.requestReturnsOk())
                        .extract()
                        .response();

        String identifierTypeUUID = responseGet2.jsonPath().getString("results[0].uuid");

        softy.assertThat(identifierTypeUUID).isNotBlank();

        System.out.println("identifierTypeUUID: " + identifierTypeUUID);

        // 4. Get location UUID: retrieve any location uuid from list, e.g. "Community Outreach" uuid
        // GET http://localhost/openmrs/ws/rest/v1/location?v=default
        Response responseGet3 =
                given()
                        .spec(RequestSpecs.adminSpec())                        .param("v", "default")
                        .when()
                        .get("location")
                        .then()
                        .spec(ResponseSpecs.requestReturnsOk())
                        .extract()
                        .response();

        String locationUUID = responseGet3.jsonPath().getString("results[0].uuid");

        softy.assertThat(locationUUID).isNotBlank();

        System.out.println("locationUUID: " + locationUUID);

        // 5. Create Patient: authorized user can create patient
        // POST http://localhost/openmrs/ws/rest/v1/patient
        PatientRequest patient = PatientRequest.builder()
                .identifiers(List.of(
                        Identifier.builder()
                                .identifier(identifier)
                                .identifierType(identifierTypeUUID)
                                .location(locationUUID)
                                .preferred(true)
                                .build()
                ))
                .person(PersonRequest.builder()
                        .gender("M")
                        .age(78)
                        .birthdateEstimated(false)
                        .dead(false)
                        .deathDate(null)
                        .causeOfDeath(null)
                        .names(List.of(
                                Name.builder()
                                        .givenName("Kris")
                                        .familyName("Norman")
                                        .build()
                        ))
                        .addresses(List.of(
                                Address.builder()
                                        .address1("123, 1st Street")
                                        .cityVillage("Boston")
                                        .country("USA")
                                        .postalCode("57332")
                                        .build()
                        ))
                        .build()
                )
                .build();

        // create patient
        PatientResponse actualPatient = new AdminCreatePatientRequest(
                RequestSpecs.adminSpec(), ResponseSpecs.entityWasCreated())
                .post(patient)
                .extract()
                .as(PatientResponse.class);

        softy.assertThat(actualPatient.getPerson().getPreferredName().getDisplay())
                .contains(patient.getPerson().getNames().getFirst().getGivenName());
/**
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

        softy.assertThat(displayName).contains(name);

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

        softy.assertThat(responseGet5.getUuid()).isEqualTo(actualPatient.getUuid());
*/
    }
}