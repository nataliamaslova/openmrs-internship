package org.openmrs.testing.api.requests.requesters;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.apache.http.HttpStatus;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.requests.enums.PatientEndpoint;
import org.openmrs.testing.api.requests.interfaces.CrudInterface;

import static io.restassured.RestAssured.given;

public class CrudRequesters extends HttpRequest implements CrudInterface {

    public CrudRequesters(RequestSpecification requestSpecification, PatientEndpoint patientEndpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, patientEndpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse get(String uuid) {
        return null;
    }

    @Override
    public ValidatableResponse create(BaseModel model) {
//        // 1. Get identifiersource UUID: retrieve the first uuid from list
//        // GET http://localhost/openmrs/ws/rest/v1/idgen/identifiersource?v=full
//        Response response =
//                given()
//                        .spec(requestSpecification)
//                        .param("v", "full") // убрать этот хардкод - положить в спеку?
//                        .when()
//                        .get(PatientEndpoint.GET_IDENTIFIER_SOURCE.getUrl())
//                        .then()
//                        .statusCode(HttpStatus.SC_OK)
//                        .extract()
//                        .response();
//
//        String identifiersourceUUID = response.jsonPath().getString("results[0].uuid");
//
//        softly.assertThat(identifiersourceUUID).isNotBlank();
//
//        // 2. Get identifier from POST
//        // Apply uuid from previous Get between identifiersource and identifier
//        // POST http://localhost/openmrs/ws/rest/v1/idgen/identifiersource/8549f706-7e85-4c1d-9424-217d50a2988b/identifier
//        Response responsePost =
//                given()
//                        .contentType(ContentType.JSON)
//                        .accept(ContentType.JSON)
//                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
//                        .body("{}")
//                        .when()
//                        .post("/idgen/identifiersource/" + identifiersourceUUID + "/identifier")
//                        .then()
//                        .statusCode(HttpStatus.SC_CREATED)
//                        .extract()
//                        .response();
//
//        String identifier = responsePost.jsonPath().getString("identifier");
//
//        softly.assertThat(identifier).isNotBlank();
//
//        // 3. Get patientidentifiertype UUID: retrieve "OpenMRS ID" uuid
//        // GET http://localhost/openmrs/ws/rest/v1/patientidentifiertype?v=default
//        Response responseGet2 =
//                given()
//                        .contentType(ContentType.JSON)
//                        .accept(ContentType.JSON)
//                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
//                        .param("v", "default")
//                        .when()
//                        .get("patientidentifiertype")
//                        .then()
//                        .statusCode(HttpStatus.SC_OK)
//                        .extract()
//                        .response();
//
//        String identifierTypeUUID = responseGet2.jsonPath().getString("results[0].uuid");
//
//        softy.assertThat(identifierTypeUUID).isNotBlank();
//
//        // 4. Get location UUID: retrieve any location uuid from list, e.g. "Community Outreach" uuid
//        // GET http://localhost/openmrs/ws/rest/v1/location?v=default
//        Response responseGet3 =
//                given()
//                        .contentType(ContentType.JSON)
//                        .accept(ContentType.JSON)
//                        .header("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
//                        .param("v", "default")
//                        .when()
//                        .get("location")
//                        .then()
//                        .statusCode(HttpStatus.SC_OK)
//                        .extract()
//                        .response();
//
//        String locationUUID = responseGet3.jsonPath().getString("results[0].uuid");
//
//        softy.assertThat(locationUUID).isNotBlank();
        return null;
    }

    @Override
    public ValidatableResponse delete(String uuid) {
        return null;
    }
}
