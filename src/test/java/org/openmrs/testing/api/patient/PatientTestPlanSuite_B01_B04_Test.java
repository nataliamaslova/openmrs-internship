package org.openmrs.testing.api.patient;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.response.Response;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.ErrorDetails;
import org.openmrs.testing.api.models.error_response.FieldError;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonAttributeResponse;
import org.openmrs.testing.api.requests.steps.PatientSteps;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

@Epic("Patients")
@Feature("Patient registration")
@Tag("api")
@Tag("patient")
public class PatientTestPlanSuite_B01_B04_Test extends BaseApiTest {

	private TestDataFactory factory;
	private PatientSteps patients;

	@BeforeEach
	void initSteps() {
		factory = new TestDataFactory(requestSpecification);
		patients = new PatientSteps(requestSpecification);
	}

	@Test
	@Tag("P0")
	@Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
	@DisplayName("B-01 API | Registering a patient with a full set of valid data")
	void registersPatientWithFullValidData() {
		String phone = RandomData.randomDigits(10);
		PatientRequest request = factory.patientWithPhone(phone);

		PatientResponse saved = patients.getPatient(entities.createPatient(request).getUuid());

		softly.assertThat(saved.isVoided()).as("patient is active").isFalse();
		assertThatModels(request, saved).match(softly);

		softly.assertThat(saved.getPerson().getAttributes())
				.as("telephone number attribute")
				.extracting(PersonAttributeResponse::getValue)
				.contains(phone);
	}

	@Test
	@Tag("P0")
	@Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
	@DisplayName("B-02 API | Registering a patient with required fields only")
	void registersPatientWithRequiredFieldsOnly() {
		PatientRequest request = factory.patientWithRequiredFieldsOnly();

		PatientResponse saved = patients.getPatient(entities.createPatient(request).getUuid());

		softly.assertThat(saved.isVoided()).as("patient is active").isFalse();
		assertThatModels(request, saved).match(softly);
	}

	@ParameterizedTest(name = "B-03 | Empty required field: {0}")
	@MethodSource("emptyRequiredFields")
	@Tag("P0")
	@Tag("negative")
    @Severity(SeverityLevel.CRITICAL)
	@DisplayName("B-03 API | Registering a patient with an empty required field — reject")
	void rejectsPatientWithEmptyRequiredField(Consumer<PatientRequest> makeFieldEmpty, String expectedField) {
		PatientRequest request = factory.validPatientRequest();
		makeFieldEmpty.accept(request);

		ErrorDetails error = rejectedWithBadRequest(entities.attemptCreatePatient(request));

		softly.assertThat(error.getMessage()).as("error message").isNotBlank();
		softly.assertThat(error.describe())
				.as("the error points to the empty field '%s'", expectedField)
				.containsIgnoringCase(expectedField);
	}

	static Stream<Arguments> emptyRequiredFields() {
		return Stream.of(
				emptyField("no identifiers", p -> p.setIdentifiers(List.of()), "identifier"),
				emptyField("empty identifier number", p -> identifier(p).setIdentifier(""), "identifier"),
				emptyField("identifier without a type", p -> identifier(p).setIdentifierType(null), "identifierType"),
				emptyField("no names", p -> p.getPerson().setNames(List.of()), "name"),
				emptyField("empty given name", p -> name(p).setGivenName(""), "givenName"),
				emptyField("no gender", p -> p.getPerson().setGender(null), "gender")
		);
	}


	@Disabled("Known bug: API accepts a patient with an empty family name (201 instead of 400)")
	@Tag("known-bug")
	@Test
	@Tag("P0")
	@Tag("negative")
    @Severity(SeverityLevel.CRITICAL)
	@DisplayName("B-03.1 API | Registering a patient with an empty family name — reject")
	void rejectsPatientWithEmptyFamilyName() {
		PatientRequest request = factory.validPatientRequest();
		name(request).setFamilyName("");

		ErrorDetails error = rejectedWithBadRequest(entities.attemptCreatePatient(request));

		softly.assertThat(error.getMessage()).as("error message").isNotBlank();
		softly.assertThat(error.describe())
				.as("the error points to the empty field 'familyName'")
				.containsIgnoringCase("familyName");
	}

	@Test
	@Tag("P0")
	@Tag("negative")
    @Severity(SeverityLevel.CRITICAL)
	@DisplayName("B-04 API | Registering a patient with a future birthdate — reject")
	void rejectsPatientWithBirthdateInFuture() {
		PatientRequest request = factory.patientWithBirthdateInFuture();

		ErrorDetails error = rejectedWithBadRequest(entities.attemptCreatePatient(request));

		softly.assertThat(error.getBirthdateErrors())
				.as("birthdate field errors")
				.isNotEmpty()
				.extracting(FieldError::getMessage)
				.allSatisfy(message -> assertThat(message).isNotBlank());
	}

	private static ErrorDetails rejectedWithBadRequest(Response response) {
		assertThat(response.statusCode()).as("HTTP status").isEqualTo(HttpStatus.SC_BAD_REQUEST);
		ErrorDetails error = response.as(ApiErrorResponse.class).getError();
		assertThat(error).as("error in the response body").isNotNull();
		return error;
	}

	private static Arguments emptyField(String name, Consumer<PatientRequest> makeEmpty, String expectedField) {
		return Arguments.of(Named.of(name, makeEmpty), expectedField);
	}

	private static IdentifierRequest identifier(PatientRequest patient) {
		return patient.getIdentifiers().getFirst();
	}

	private static NameRequest name(PatientRequest patient) {
		return patient.getPerson().getNames().getFirst();
	}
}
