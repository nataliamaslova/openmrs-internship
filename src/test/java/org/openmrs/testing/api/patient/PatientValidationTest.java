package org.openmrs.testing.api.patient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.constants.ApiErrorMessage;
import org.openmrs.testing.api.constants.TestMessages;
import org.openmrs.testing.api.generators.PatientLengthField;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.FieldError;
import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonAttributeRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonAttributeResponse;
import org.openmrs.testing.api.models.patient_response.PreferredAddress;
import org.openmrs.testing.api.models.patient_response.PreferredName;


import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.util.List;
import java.util.Map;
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
    @Tag("negative")
    @Tag("critical")
    void rejectsPatientCreationWhenBirthdateIsMoreThan140YearsAgo() {
        PatientRequest patient = testDataFactory.patientWithBirthdateMoreThan140YearsAgo();

        ApiErrorResponse errorResponse = entities.attemptCreatePatient(patient)
                .then()
                .spec(ResponseSpecs.badRequest())
                .extract()
                .as(ApiErrorResponse.class);
        assertThat(errorResponse.getError().getBirthdateErrors())
                .extracting(FieldError::getMessage)
                .contains(ApiErrorMessage.NONSENSICAL_DATE);
    }

    /**
     * Verifies the current behavior of OpenMRS when format
     * validation for optional fields is not configured.
     * Non-standard phone, email, and postal code values
     * are accepted and persisted without modification.
     */
    @DisplayName("B-06 | Accept patient data with non-standard phone, email, or postal code formats")
    @Tag("positive")
    @Tag("critical")
    @ParameterizedTest(name = "Non-standard {0} format: {1}")
    @MethodSource("invalidPatientFormats")
    void createsPatientWithNonStandardContactAndPostalFormats(
            PatientFormatField field, String value
    ) {
        PatientRequest patient = field.prepare(testDataFactory, value);
        PatientResponse createdPatient = entities.createPatient(patient);

        assertThat(createdPatient.getUuid()).isNotBlank();

        PatientResponse savedPatient = patientSteps.getPatient(createdPatient.getUuid());

        assertThat(field.readSavedValue(savedPatient))
                .as("Saved value for %s", field)
                .isEqualTo(value);

    }

    private static Stream<Arguments> invalidPatientFormats() {
        return Stream.of(
                Arguments.of(PatientFormatField.PHONE, "abc"),
                Arguments.of(PatientFormatField.EMAIL, "invalid-email"),
                Arguments.of(PatientFormatField.POSTAL_CODE, "###")
        );
    }

    @DisplayName("B-07 | Preserve apostrophes, hyphens, and accented letters in patient names")
    @Tag("positive")
    @Tag("critical")
    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("patientNamesWithSpecialCharacters")
    void preservesSpecialCharactersInPatientNames(String givenName, String familyName) {
        // Фабрика получает OpenMRS ID и собирает запрос с именем и фамилией из параметров теста.
        PatientRequest patient = testDataFactory.patientWithSpecialCharactersInName(givenName, familyName);

        PatientResponse createdPatient = entities.createPatient(patient);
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


    @DisplayName("B-08-00| Preserve patient field values within the length limit")
    @Tag("positive")
    @Tag("high")
    @ParameterizedTest(name = "{0}, length {1}")
    @MethodSource("patientFieldLengthsWithinLimit")
    void preservesPatientFieldValueWithinLengthLimit(PatientLengthField field, int length) {
        // Здесь проверим, что значение сохранилось целиком.
        PatientRequest request = testDataFactory.patientWithFieldLength(field, length);
        String expectedValue = field.readFromRequest(request);

        String patientUuid = entities.createPatient(request).getUuid();
        PatientResponse savedPatient = patientSteps.getPatient(patientUuid);

        String actualValue = field.readFromResponse(savedPatient, request);

        assertThat(actualValue).isEqualTo(expectedValue);
    }

    private static Stream<Arguments> patientFieldLengthsWithinLimit() {
        return Stream.of(PatientLengthField.values())
                .flatMap(field -> Stream.of(
                        Arguments.of(field, field.getMaxLength() - 1),
                        Arguments.of(field, field.getMaxLength())
                ));
    }

    /**
     * B-08-01 expects HTTP 400 for values exceeding the field length limit.
     * // On the local QA distribution, COUNTRY, PHONE, and EMAIL return HTTP 500
     * // at 51 characters. For COUNTRY, the response reports a database length error("Data too long for column 'country'").
     */
    @Disabled
    @Tag("known-bug")
    @DisplayName("B-08-01 | Reject patient field values over the length limit")
    @Tag("negative")
    @Tag("high")
    @ParameterizedTest(name = "{0}, length {1}")
    @MethodSource("patientFieldLengthsOverLimit")
    void rejectsPatientFieldValueOverLengthLimit(PatientLengthField field, int length) {
        //фабрика берёт обычный запрос на регистрацию пациента и заменяет в нём только город на строку из 256 символов.
        PatientRequest request = testDataFactory.patientWithFieldLength(field, length);
        //отправляем запрос и получаем ответ
        ApiErrorResponse response = entities.attemptCreatePatient(request)
                .then()
                .spec(ResponseSpecs.badRequest())
                .extract()
                .as(ApiErrorResponse.class);
        //сохраняем все ошибки по полям, которые сервер прислал в блоке "fieldErrors"
        Map<String, List<FieldError>> fieldErrors = response.getError().getFieldErrors();
        assertThat(fieldErrors).as("Validation errors for %s", field).isNotEmpty();

        // Собираем ошибки всех полей в один список, чтобы проверить код ошибки и лимит в сообщении.
        List<FieldError> errors = fieldErrors.values().stream().flatMap(List::stream).toList();
        assertThat(errors)
                .as("Length validation error for %s at length %s", field, length)
                .anySatisfy(error -> {
                    assertThat(error.getCode()).isEqualTo(ApiErrorMessage.EXCEEDED_MAX_LENGTH_CODE);
                    assertThat(error.getMessage()).contains("maximum length of " + field.getMaxLength());
                });
    }

    //прогоняем енам с длинами
    private static Stream<Arguments> patientFieldLengthsOverLimit() {
        return Stream.of(PatientLengthField.values())
                .map(field -> Arguments.of(field, field.getMaxLength() + 1));
    }

    @Disabled("B-09: 🔴Repeating registration with the same personal details "
            + "and a new OpenMRS ID creates a second record without warning on the test stand.")
    @Test
    @DisplayName("B-09 | Repeat registration must not silently create a duplicate patient")
    @Tag("negative")
    @Tag("critical")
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


    @Test
    @DisplayName("B-10 | Reject an identifier already assigned to another patient")
    @Tag("negative")
    @Tag("high")
    void rejectsIdentifierAlreadyAssignedToAnotherPatient() {
        PatientRequest firstRequest = testDataFactory.validPatientRequest();
        IdentifierRequest occupiedIdentifier = firstRequest.getIdentifiers().getFirst();
        String firstPatientUuid = entities.createPatient(firstRequest).getUuid();

        PatientRequest secondRequest = testDataFactory.validPatientRequest();
        secondRequest.setIdentifiers(List.of(occupiedIdentifier));

        patientSteps.createPatientExpectingBadRequest(secondRequest);

        assertThat(patientSteps.findPatientUuids(occupiedIdentifier.getIdentifier()))
                .as(TestMessages.IDENTIFIER_SHOULD_BELONG_ONLY_TO_FIRST_PATIENT)
                .containsExactly(firstPatientUuid);
    }


    @DisplayName("B-11-API | Find a patient immediately after registration")
    @Tag("negative")
    @Tag("critical")
    @ParameterizedTest(name = "Find patient by {0}")
    @ValueSource(strings = {"name", "OpenMRS ID"})
    void findsPatientImmediatelyAfterRegistration(String searchBy) {
        // Build the search query from the same patient data used for registration.

        // Phone search remains open: GET /patient?q=<phone> returned HTTP 200 with no matches
        // in both the automated test and Postman, even with Telephone Number marked as searchable.

        //можно вынести эти три строки подготовки, но получится очень худенький тест
        PatientRequest patient = testDataFactory.validPatientRequest(); // prepare patient data for registration
        String query = patientSteps.buildSearchQuery(searchBy, patient);
        String patientUuid = entities.createPatient(patient).getUuid();

        assertThat(patientUuid)
                .as(TestMessages.REGISTERED_PATIENT_UUID_IS_NOT_BLANK)
                .isNotBlank();

        assertThat(patientSteps.findPatientUuids(query))
                .as(TestMessages.PATIENT_SEARCH_RETURNS_NEWLY_REGISTERED_PATIENT, searchBy)
                .contains(patientUuid);
    }

    @Test
    @DisplayName("B-12 | Edit patient details after registration")
    @Tag("positive")
    @Tag("high")
    void editsPatientDetailsAfterRegistration() {
        // Prepare registration data with an email and a middle name.
        PatientRequest request = testDataFactory.patientWithEmailAndMiddleName();

        // Register the patient and capture the UUID for the update.
        String patientUuid = entities.createPatient(request).getUuid();

        // Keep the email attribute type UUID to identify the email in the response.
        String emailTypeUuid = request.getPerson().getAttributes().getFirst().getAttributeType();

        // Generate a different given name, middle name, and family name.
        NameRequest updatedName = testDataFactory.generateNewFullName(request);

        // Generate a new street address, city, country, and postal code
        Address updatedAddress = testDataFactory.generateNewAddress(request);

        // Generate a different email address using the same attribute type.
        PersonAttributeRequest updatedEmail = testDataFactory.generateNewEmail(request);

        // Update the name, address, and email, then fetch the patient again.
        PatientResponse savedPatient = patientSteps.updatePatientDetails(
                patientUuid, updatedName, updatedAddress, updatedEmail);

        // Read the preferred name returned by OpenMRS.
        PreferredName savedName = savedPatient.getPerson().getPreferredName();

        // Read the preferred address returned by OpenMRS.
        PreferredAddress savedAddress = savedPatient.getPerson().getPreferredAddress();

        softly.assertThat(savedPatient.getUuid()).isEqualTo(patientUuid);
        softly.assertThat(savedName.getGivenName()).isEqualTo(updatedName.getGivenName());
        softly.assertThat(savedName.getMiddleName()).isEqualTo(updatedName.getMiddleName());
        softly.assertThat(savedName.getFamilyName()).isEqualTo(updatedName.getFamilyName());
        softly.assertThat(savedAddress.getAddress1()).isEqualTo(updatedAddress.getAddress1());
        softly.assertThat(savedAddress.getCityVillage()).isEqualTo(updatedAddress.getCityVillage());
        softly.assertThat(savedAddress.getCountry()).isEqualTo(updatedAddress.getCountry());
        softly.assertThat(savedAddress.getPostalCode()).isEqualTo(updatedAddress.getPostalCode());

        softly.assertThat(savedPatient.getPerson().getAttributes())
                .filteredOn(attribute -> emailTypeUuid.equals(attribute.getAttributeType().getUuid()))
                .extracting(PersonAttributeResponse::getValue)
                .containsExactly(updatedEmail.getValue());
    }
}
