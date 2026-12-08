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
import org.openmrs.testing.api.constants.PersonAttributeTypeNames;
import org.openmrs.testing.api.constants.TestMessages;
import org.openmrs.testing.api.generators.PatientLengthField;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.FieldError;
import org.openmrs.testing.api.models.patient_request.*;
import org.openmrs.testing.api.models.patient_response.*;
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


    @DisplayName("B-08-00| Preserve patient field values within the length limit")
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

    @DisplayName("B-08-01 | Reject patient field values over the length limit")
    //🔴 B-08-01 expects HTTP 400 for values exceeding the field length limit.
    // On the local QA distribution, COUNTRY, PHONE, and EMAIL return HTTP 500
    // at 51 characters. For COUNTRY, the response reports a database length error("Data too long for column 'country'").
    @ParameterizedTest(name = "{0}, length {1}")
    @MethodSource("patientFieldLengthsOverLimit")
    void rejectsPatientFieldValueOverLengthLimit(PatientLengthField field, int length) {
        //фабрика берёт обычный запрос на регистрацию пациента и заменяет в нём только город на строку из 256 символов.
        PatientRequest request = testDataFactory.patientWithFieldLength(field, length);
        //отправляем запрос и получаем ответ
        ApiErrorResponse response = patientSteps.createPatientExpectingBadRequest(request);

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

    @Test
    @DisplayName("B-12 | Edit patient details after registration")
    void editsPatientDetailsAfterRegistration() {
        PatientRequest request = testDataFactory.patientWithAttribute(
                PersonAttributeTypeNames.EMAIL, "anna.before@example.com");
        NameRequest originalName = request.getPerson().getNames().getFirst();
        originalName.setGivenName("Anna");
        originalName.setMiddleName("Marie");
        originalName.setFamilyName("Miller");

        String patientUuid = entities.createPatient(request).getUuid();
        PersonResponse registeredPerson = patientSteps.getPatient(patientUuid).getPerson();
        String personUuid = registeredPerson.getUuid();
        String emailTypeUuid = request.getPerson().getAttributes().getFirst().getAttributeType();

        PersonAttributeResponse registeredEmail = registeredPerson.getAttributes().stream()
                .filter(attribute -> emailTypeUuid.equals(attribute.getAttributeType().getUuid()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Registered patient's email was not found"));

        NameRequest updatedName = NameRequest.builder()
                .givenName("Emma")
                .middleName("Louise")
                .familyName("Fischer")
                .build();

        Address updatedAddress = Address.builder()
                .address1("24 Linden Street")
                .cityVillage("Berlin")
                .country("Germany")
                .postalCode("10115")
                .build();

        PersonAttributeRequest updatedEmail = PersonAttributeRequest.builder()
                .attributeType(emailTypeUuid)
                .value("emma.after@example.com")
                .build();

        patientSteps.updatePatientName(personUuid, registeredPerson.getPreferredName().getUuid(), updatedName);
        patientSteps.updatePatientAddress(personUuid, registeredPerson.getPreferredAddress().getUuid(), updatedAddress);
        patientSteps.updatePatientAttribute(personUuid, registeredEmail.getUuid(), updatedEmail);

        PatientResponse savedPatient = patientSteps.getPatient(patientUuid);
        PreferredName savedName = savedPatient.getPerson().getPreferredName();
        PreferredAddress savedAddress = savedPatient.getPerson().getPreferredAddress();

        assertThat(savedPatient.getUuid()).isEqualTo(patientUuid);
        assertThat(savedName.getGivenName()).isEqualTo(updatedName.getGivenName());
        assertThat(savedName.getMiddleName()).isEqualTo(updatedName.getMiddleName());
        assertThat(savedName.getFamilyName()).isEqualTo(updatedName.getFamilyName());
        assertThat(savedAddress.getAddress1()).isEqualTo(updatedAddress.getAddress1());
        assertThat(savedAddress.getCityVillage()).isEqualTo(updatedAddress.getCityVillage());
        assertThat(savedAddress.getCountry()).isEqualTo(updatedAddress.getCountry());
        assertThat(savedAddress.getPostalCode()).isEqualTo(updatedAddress.getPostalCode());
        assertThat(savedPatient.getPerson().getAttributes())
                .filteredOn(attribute -> emailTypeUuid.equals(attribute.getAttributeType().getUuid()))
                .extracting(PersonAttributeResponse::getValue)
                .containsExactly(updatedEmail.getValue());
    }
}