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
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonAttributeTypesResponse;
import org.openmrs.testing.api.models.patient_response.PreferredName;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.openmrs.testing.api.specs.ResponseSpecs;

public class PatientValidationTest extends BaseApiTest {
    @Test
    @DisplayName("B-05 | Reject patient creation when birthdate is more than 140 years ago")
    void rejectsPatientCreationWhenBirthdateIsMoreThan140YearsAgo() {
        PatientSteps patientSteps = new PatientSteps(requestSpecification);

        TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);
        PatientRequest patient = testDataFactory.patientWithBirthdateMoreThan140YearsAgo();

        ApiErrorResponse errorResponse = patientSteps
                .createPatient(patient, ResponseSpecs.badRequest())
                .extract()
                .as(ApiErrorResponse.class);

        assertThat(errorResponse.getError().getBirthdateErrors())
                .extracting(FieldError::getMessage)
                .contains(ApiErrorMessage.NONSENSICAL_DATE);
    }


    @DisplayName("B-06 | Accept patient data with non-standard phone, email, or postal code formats")
    @ParameterizedTest(name = "Non-standard {0} format: {1}")
    @MethodSource("invalidPatientFormats")
    void createsPatientWithNonStandardContactAndPostalFormats(
            PatientFormatField field, String value
    ) {
        TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);
        PatientRequest patient = testDataFactory.validPatientRequest();
        PersonRequest person = patient.getPerson();

        switch (field) {
            case POSTAL_CODE -> person.getAddresses().getFirst().setPostalCode(value);
            case PHONE, EMAIL -> {
                String attributeTypeName = field == PatientFormatField.EMAIL
                        ? PersonAttributeTypeNames.EMAIL
                        : PersonAttributeTypeNames.TELEPHONE_NUMBER;

                PersonAttributeRequest attribute = PersonAttributeRequest.builder()
                        .attributeType(findAttributeTypeUuid(attributeTypeName))
                        .value(value)
                        .build();

                person.setAttributes(List.of(attribute));
            }
        }

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        PatientResponse createdPatient = patientSteps.createPatient(patient);

        assertThat(createdPatient.getUuid()).isNotBlank();
    }

    private String findAttributeTypeUuid(String attributeTypeName) {
        ResponseSpecification okResponseSpec = ResponseSpecs.ok();
        PersonAttributeTypeRequester requester = new PersonAttributeTypeRequester(
                requestSpecification,
                ReferenceEndpoint.GET_PERSON_ATTRIBUTE_TYPES,
                okResponseSpec
        );

        return requester.getAll().getResults().stream()
                .filter(type -> attributeTypeName.equals(type.getDisplay()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        TestErrorMessages.PERSON_ATTRIBUTE_TYPE_NOT_FOUND.formatted(attributeTypeName)
                ))
                .getUuid();
    }

    private static Stream<Arguments> invalidPatientFormats() {
        return Stream.of(
                Arguments.of(PatientFormatField.PHONE, "abc"),
                Arguments.of(PatientFormatField.EMAIL, "invalid-email"),
                Arguments.of(PatientFormatField.POSTAL_CODE, "###")
        );
    }

    @DisplayName("B-07 | Preserve apostrophes, hyphens, and accented letters in patient names")
    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("patientNamesWithSpecialCharacters")
    void preservesSpecialCharactersInPatientNames(String givenName, String familyName) {
        //создаёт объект фабрики и передаёт ему настройки запросов к OpenMRS.
        //Первый раз передаём requestSpecification фабрике, чтобы её внутренний PatientSteps мог обратиться к OpenMRS за идентификатором.
        TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);

        //фабрика через PatientSteps обращается к API за идентификатором, а затем собирает PatientRequest
        PatientRequest patient = testDataFactory.patientWithSpecialCharactersInName(givenName, familyName);

        //Второй раз ту же requestSpecification мы передаём в PatientSteps, созданный в самом тесте.
        // Через него тест отправляет готовый PatientRequest на регистрацию и потом читает сохранённую карточку.
        // То есть настройки одни и те же, а объектов PatientSteps два.
        PatientSteps patientSteps = new PatientSteps(requestSpecification);//test creates its own object

        PatientResponse createdPatient = patientSteps.createPatient(patient);
        String patientUuid = createdPatient.getUuid();

        assertThat(patientUuid).isNotBlank();

        PatientResponse savedPatient = patientSteps.getPatient(patientUuid);
        PreferredName savedName = savedPatient.getPerson().getPreferredName();

        assertThat(savedName.getGivenName()).isEqualTo(givenName);
        assertThat(savedName.getFamilyName()).isEqualTo(familyName);

    }

    private static Stream<Arguments> patientNamesWithSpecialCharacters() {
        return Stream.of(
                Arguments.of("Mary", "O'Brien"),        // обычный апостроф
                Arguments.of("Mary-Jane", "Smith"),     // дефис
                Arguments.of("Émilie", "Tremblay"),     // É
                Arguments.of("François", "Gagnon"),     // ç
                Arguments.of("Noël", "Bouchard"),       // ë
                Arguments.of("Anaïs", "Roy"),           // ï
                Arguments.of("Hélène", "Lefebvre"),      // é и è
                Arguments.of("Camille", "D’Amours"),  // типографский апостроф ’
                Arguments.of("Benoît", "Pelletier"),    // î — accent circonflexe
                Arguments.of("Jörg", "Schäfer"),      // ö и ä
                Arguments.of("Jürgen", "Groß")      // ü , ß
        );
    }

         // B09 — Duplicate patient registration.
        // Create a patient, then repeat POST /patient with the same personal details and a new OpenMRS ID.
        // Expected: The API flags the potential duplicate before creating a second record.
        // Actual: The API returns HTTP 201 Created and creates a duplicate without warning.
        // Treat HTTP 201 on the second request as a test failure.


    @Test
    @DisplayName("B-09 | Repeat registration must not silently create a duplicate patient")
    void doesNotSilentlyCreateDuplicatePatient() {
        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);

        PatientRequest patient = testDataFactory.validPatientRequest();
        PatientResponse firstPatient = patientSteps.createPatient(patient);
        assertThat(firstPatient.getUuid()).isNotBlank();

        // Keep the same personal data and use a fresh OpenMRS identifier.
        patient.setIdentifiers(List.of(patientSteps.preparePatientIdentifier()));

        ResponseSpecification captureResponse = new ResponseSpecBuilder().build();

        int duplicateStatusCode = patientSteps.createPatient(patient, captureResponse)
                .extract()
                .statusCode();

        // B-09: the stand currently creates a second record without a duplicate warning.
        assertNotEquals(
                201,
                duplicateStatusCode,
                TestErrorMessages.DUPLICATE_PATIENT_REGISTRATION_RETURNED_CREATED
        );
    }
}