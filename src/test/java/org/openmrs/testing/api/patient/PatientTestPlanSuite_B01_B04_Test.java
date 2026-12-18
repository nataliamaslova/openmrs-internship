package org.openmrs.testing.api.patient;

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
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

/**
 * Регистрация пациента (тест-план, блок B):
 * B-01  (P0)  Регистрация пациента с полным набором валидных данных
 * B-02  (P0)  Регистрация только с обязательными полями
 * B-03  (P0)  Пустые обязательные поля — отказ с понятными сообщениями: параметризация
 * B-031 (P0)  Пустая фамилия — отказ (known bug: API возвращает 201)
 * B-04  (P0)  Дата рождения в будущем — отказ
 *
 * Обязательные поля по документации REST API: хотя бы один идентификатор
 * (identifier, identifierType, location), хотя бы одно имя и пол.
 * Пациенты создаются через TestEntityManager (entities) и удаляются после теста,
 * в том числе если сервер по ошибке создал пациента в негативном сценарии
 */
@Tag("api")
@Tag("patient")
public class PatientTestPlanSuite_B01_B04_Test extends BaseApiTest {

    private TestDataFactory factory;
    private PatientSteps patients;

    /** Выполняется после @BeforeEach базового класса:
     * requestSpecification и entities уже созданы */
    @BeforeEach
    void initSteps() {
        factory = new TestDataFactory(requestSpecification);
        patients = new PatientSteps(requestSpecification);
    }

    @Test
    @Tag("P0")
    @DisplayName("B-01 | Регистрация пациента с полным набором валидных данных")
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
    @DisplayName("B-02 | Регистрация только с обязательными полями")
    void registersPatientWithRequiredFieldsOnly() {
        PatientRequest request = factory.patientWithRequiredFieldsOnly();

        PatientResponse saved = patients.getPatient(entities.createPatient(request).getUuid());

        softly.assertThat(saved.isVoided()).as("patient is active").isFalse();
        // дата рождения и адрес не отправлялись: правило сравнения требует, чтобы их не было и в ответе
        assertThatModels(request, saved).match(softly);
    }

    @ParameterizedTest(name = "B-03 | Пустое обязательное поле: {0}")
    @MethodSource("emptyRequiredFields")
    @Tag("P0")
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
                emptyField("нет идентификаторов", p -> p.setIdentifiers(List.of()), "identifier"),
                emptyField("пустой номер идентификатора", p -> identifier(p).setIdentifier(""), "identifier"),
                emptyField("идентификатор без типа", p -> identifier(p).setIdentifierType(null), "identifierType"),
                emptyField("нет имён", p -> p.getPerson().setNames(List.of()), "name"),
                emptyField("пустое имя", p -> name(p).setGivenName(""), "givenName"),
                emptyField("нет пола", p -> p.getPerson().setGender(null), "gender")
        );
    }

    /**
     * B-031: в форме регистрации фамилия обязательна ("Family name is required"),
     * но REST API принимает пациента с пустой фамилией.
     * Ожидается: 400 и ошибка по полю familyName.
     * Фактически: 201 Created, пациент создаётся без фамилии.
     * Тест отключён до исправления дефекта; если пациент создан, он удаляется в cleanup
     */
    @Disabled("Known bug: API accepts a patient with an empty family name (201 instead of 400)")
    @Tag("known-bug")
    @Test
    @Tag("P0")
    @DisplayName("B-031 Пустая фамилия — отказ с понятным сообщением")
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
    @DisplayName("B-04 | Дата рождения в будущем — отказ")
    void rejectsPatientWithBirthdateInFuture() {
        PatientRequest request = factory.patientWithBirthdateInFuture();

        ErrorDetails error = rejectedWithBadRequest(entities.attemptCreatePatient(request));

        softly.assertThat(error.getBirthdateErrors())
                .as("birthdate field errors")
                .isNotEmpty()
                .extracting(FieldError::getMessage)
                .allSatisfy(message -> assertThat(message).isNotBlank());
    }

    // вспомогательные методы

    /** Отказ с кодом 400 и разобранным телом ошибки;
     * без них дальше проверять нечего */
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
