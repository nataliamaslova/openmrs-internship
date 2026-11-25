package org.openmrs.testing.api.patient;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.constants.ApiErrorMessage;
import org.openmrs.testing.api.constants.PersonAttributeTypeNames;
import org.openmrs.testing.api.constants.TestErrorMessages;
import org.openmrs.testing.api.generation.TestDataFactory;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.FieldError;
import org.openmrs.testing.api.models.patient_request.*;
import org.openmrs.testing.api.models.patient_response.PersonAttributeTypesResponse;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.PersonAttributeTypeRequester;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import static org.assertj.core.api.Assertions.assertThat;

import org.apache.http.HttpStatus;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;

import org.junit.jupiter.api.DisplayName;
import org.openmrs.testing.api.specs.ResponseSpecs;

public class PatientValidationTest extends BaseApiTest {
    @Test
    @DisplayName("B-05 | Reject patient creation when birthdate is more than 140 years ago")
    void rejectsPatientCreationWhenBirthdateIsMoreThan140YearsAgo() {
        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        IdentifierRequest identifier = patientSteps.preparePatientIdentifier();

        PatientRequest patient = TestDataFactory.patientWithBirthdateMoreThan140YearsAgo(
                identifier.getIdentifier(),
                identifier.getIdentifierType(),
                identifier.getLocation()
        );

        ApiErrorResponse errorResponse = patientSteps
                .createPatient(patient, ResponseSpecs.badRequest())
                .extract()
                .as(ApiErrorResponse.class);

        assertThat(errorResponse.getError().getBirthdateErrors())
                .extracting(FieldError::getMessage)
                .contains(ApiErrorMessage.NONSENSICAL_DATE);
    }


    @DisplayName("B06 | Create patient with unusual phone, email, or postal code formats")
    @ParameterizedTest(name = "Invalid {0} format")
    @MethodSource("invalidPatientFormats")
    void rejectsPatientCreationWithInvalidFormat(String field, String invalidValue) {

        ResponseSpecification okResponseSpec = new ResponseSpecBuilder()
                .expectStatusCode(HttpStatus.SC_OK)
                .build();

        PersonAttributeTypeRequester requester = new PersonAttributeTypeRequester(
                requestSpecification,
                ReferenceEndpoint.GET_PERSON_ATTRIBUTE_TYPES,
                okResponseSpec
        );

        String attributeTypeName = "email".equals(field)
                ? PersonAttributeTypeNames.EMAIL
                : PersonAttributeTypeNames.TELEPHONE_NUMBER;

        PersonAttributeTypesResponse attributeTypes = requester.getAll();
        String phoneAttributeTypeUuid = attributeTypes.getResults().stream()
                .filter(type -> attributeTypeName.equals(type.getDisplay()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(TestErrorMessages.PHONE_ATTRIBUTE_TYPE_NOT_FOUND))
                .getUuid();

        //Prepare Identifier
        IdentifierRequest patientIdentifier =
                new PatientSteps(requestSpecification).preparePatientIdentifier();
        //prepare valid DOB
        LocalDate birthdate = LocalDate.now().minusYears(30);

        PersonAttributeRequest phoneAttribute = PersonAttributeRequest.builder()
                .attributeType(phoneAttributeTypeUuid)
                .value(invalidValue)
                .build();

        //assembling PatientRequest:
        PatientRequest patient = PatientRequest.builder()
                .identifiers(List.of(patientIdentifier))
                .person(PersonRequest.builder()
                        .gender("F")
                        .birthdate(birthdate + "T00:00:00.000+0100")
                        .birthdateEstimated(false)
                        .names(List.of(NameRequest.builder()
                                .givenName("Kelly")
                                .familyName("Layson")
                                .build()))
                        .addresses(List.of(Address.builder()
                                .address1("32, Park Lane")
                                .cityVillage("Vancouver")
                                .country("Canada")
                                .postalCode("postalCode".equals(field) ? invalidValue : "38019")
                                .build()))
                        .build())
                .build();


        PersonRequest person = patient.getPerson();

        Map<String, Object> personBody = new LinkedHashMap<>();
        personBody.put("gender", person.getGender());
        personBody.put("birthdate", person.getBirthdate());
        personBody.put("birthdateEstimated", person.isBirthdateEstimated());
        personBody.put("names", person.getNames());
        personBody.put("addresses", person.getAddresses());

        if ("phone".equals(field) || "email".equals(field)) {
            personBody.put("attributes", List.of(phoneAttribute));
        }

        Map<String, Object> requestBody = Map.of(
                "identifiers", patient.getIdentifiers(),
                "person", personBody
        );
        given()
                .spec(requestSpecification)
                .body(requestBody)
                .when()
                .post("/patient")
                .then()
                .log().ifValidationFails()
                .statusCode(HttpStatus.SC_CREATED);// fields accept all parameters
    }

    private static Stream<Arguments> invalidPatientFormats() {
        return Stream.of(
                Arguments.of("phone", "abc"),//201
                Arguments.of("email", "invalid-email"),//201
                Arguments.of("postalCode", "###")//201
        );
    }
}