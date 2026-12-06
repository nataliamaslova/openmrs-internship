package org.openmrs.testing.api.patient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.constants.ApiErrorMessage;
import org.openmrs.testing.api.constants.TestMessages;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.FieldError;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PreferredName;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class PatientValidationTest extends BaseApiTest {
    private PatientSteps patientSteps;
    private TestDataFactory testDataFactory;

    @BeforeEach
    void setUpPatientValidation() {
        patientSteps = new PatientSteps(requestSpecification);
        testDataFactory = new TestDataFactory(requestSpecification);
    }

    @Test
    @DisplayName("B-05 | Reject patient creation when birthdate is more than 140 years ago")
    void rejectsPatientCreationWhenBirthdateIsMoreThan140YearsAgo() {
        PatientRequest patient = testDataFactory.patientWithBirthdateMoreThan140YearsAgo();

        ApiErrorResponse errorResponse = patientSteps.createPatientExpectingBadRequest(patient);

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
        PatientRequest patient = field.prepare(testDataFactory, value);
        PatientResponse createdPatient = patientSteps.createPatient(patient);
        assertThat(createdPatient.getUuid()).isNotBlank();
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
        // Фабрика получает OpenMRS ID и собирает запрос с именем и фамилией из параметров теста.
        PatientRequest patient = testDataFactory.patientWithSpecialCharactersInName(givenName, familyName);

        PatientResponse createdPatient = patientSteps.createPatient(patient);
        String patientUuid = createdPatient.getUuid();

        assertThat(patientUuid).isNotBlank();

        PatientResponse savedPatient = patientSteps.getPatient(patientUuid);
        PreferredName savedName = savedPatient.getPerson().getPreferredName();

        softly.assertThat(savedName.getGivenName()).isEqualTo(givenName);
        softly.assertThat(savedName.getFamilyName()).isEqualTo(familyName);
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


    @Disabled("B-09: 🔴Repeating registration with the same personal details "
            + "and a new OpenMRS ID creates a second record without warning on the test stand.")
    @Test
    @DisplayName("B-09 | Repeat registration must not silently create a duplicate patient")
        // Create a patient, then repeat POST /patient with the same personal details and a new OpenMRS ID.
        // Expected: No patient record is found under the second OpenMRS ID after the retry.
        // Actual: The API returns HTTP 201 Created and creates a duplicate without warning.

    void doesNotSilentlyCreateDuplicatePatient() {

        PatientRequest patient = testDataFactory.validPatientRequest();
        PatientResponse firstPatient = patientSteps.createPatient(patient);
        assertThat(firstPatient.getUuid()).isNotBlank();

        // Keep the same personal data and use a fresh OpenMRS identifier.
        IdentifierRequest secondIdentifier = patientSteps.preparePatientIdentifier();
        patient.setIdentifiers(List.of(secondIdentifier));

        // Attempt to register the same patient under a new OpenMRS ID.
        patientSteps.createPatient(patient, ResponseSpecs.anyStatus());

        // Check whether a record exists under the second OpenMRS ID.
        assertThat(patientSteps.findPatientUuids(secondIdentifier.getIdentifier()))
                .as(TestMessages.SECOND_OPENMRS_ID_SEARCH_RETURNS_NO_PATIENT)
                .isEmpty();
    }

    @DisplayName("B-11 | Find a patient immediately after registration")
    @ParameterizedTest(name = "Find patient by {0}")
    @ValueSource(strings = {"name", "OpenMRS ID"})
    void findsPatientImmediatelyAfterRegistration(String searchBy) {
        // Build the search query from the same patient data used for registration.

        // Phone search remains open: GET /patient?q=<phone> returned HTTP 200 with no matches
        // in both the automated test and Postman, even with Telephone Number marked as searchable.

        //можно вынести эти три строки подготовки, но получится очень худенький тест
        PatientRequest patient = testDataFactory.validPatientRequest();// prepare patient data for registration
        String query = patientSteps.buildSearchQuery(searchBy, patient);
        String patientUuid = entities.createPatient(patient).getUuid();

        assertThat(patientUuid)
                .as(TestMessages.REGISTERED_PATIENT_UUID_IS_NOT_BLANK)
                .isNotBlank();

        assertThat(patientSteps.findPatientUuids(query))
                .as(TestMessages.PATIENT_SEARCH_RETURNS_NEWLY_REGISTERED_PATIENT, searchBy)
                .contains(patientUuid);
    }
}