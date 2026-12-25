package org.openmrs.testing.api.appointment;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.common.mapper.TypeRef;
import io.restassured.response.Response;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Appointments")
@Tag("api")
public class AppointmentsTest extends BaseApiTest {

    private String serviceUuid;
    private String locationUuid;
    private ZonedDateTime dateTime;

    @BeforeEach
    void setUpReferenceData() {
        serviceUuid = entities.getFirstAppointmentServiceUuid();
        locationUuid = entities.getFirstLocationUuid();
        dateTime = entities.createDateTime();
    }

    @Test
    @Tag("P2")
    @Tag("positive")
    @Feature("Appointment creation")
    @Severity(SeverityLevel.MINOR)
    @DisplayName("C-09 API | Creating an appointment without a doctor(service only)")
    public void createAppointmentWithoutDoctor() {
        PatientResponse patientResponse = entities.createPatient();

        ZonedDateTime end = dateTime.plusMinutes(30);

        CreateAppointmentRequest createAppointmentRequest = entities.buildAppointmentRequest(
                patientResponse.getUuid(),
                serviceUuid,
                locationUuid,
                dateTime,
                "C-09: appointment without provider"
        );

        AppointmentResponse createdAppointment = entities.createAppointment(createAppointmentRequest);

        AppointmentResponse actualAppointment = given()
                .spec(requestSpecification)
                .pathParam("uuid", createdAppointment.getUuid())
                .when()
                .get(AppointmentEndpoint.GET_BY_UUID.getUrl())
                .then()
                .spec(ResponseSpecs.ok())
                .extract()
                .as(AppointmentResponse.class);

        assertNotNull(actualAppointment.getPatient(), "В ответе отсутствует пациент");
        assertNotNull(actualAppointment.getService(), "В ответе отсутствует услуга");
        assertNotNull(actualAppointment.getLocation(), "В ответе отсутствует локация");

        assertAll(
                () -> assertEquals(
                        createdAppointment.getUuid(),
                        actualAppointment.getUuid(),
                        "UUID встречи не совпадает"
                ),
                () -> assertEquals(
                        patientResponse.getUuid(),
                        actualAppointment.getPatient().getUuid(),
                        "Встреча привязана к другому пациенту"
                ),
                () -> assertEquals(
                        serviceUuid,
                        actualAppointment.getService().getUuid(),
                        "Сохранилась другая услуга"
                ),
                () -> assertEquals(
                        locationUuid,
                        actualAppointment.getLocation().getUuid(),
                        "Сохранилась другая локация"
                ),
                () -> assertEquals(
                        "Scheduled",
                        actualAppointment.getAppointmentKind(),
                        "Некорректный appointmentKind"
                ),
                () -> assertEquals(
                        "Scheduled",
                        actualAppointment.getStatus(),
                        "Новая встреча должна иметь статус Scheduled"
                ),
                () -> assertEquals(
                        dateTime.toInstant().toEpochMilli(),
                        actualAppointment.getStartDateTime(),
                        "Дата и время начала не совпадают"
                ),
                () -> assertEquals(
                        end.toInstant().toEpochMilli(),
                        actualAppointment.getEndDateTime(),
                        "Дата и время окончания не совпадают"
                ),
                () -> assertTrue(
                        actualAppointment.getProviders() == null
                                || actualAppointment.getProviders().isEmpty(),
                        "Во встрече не должно быть назначенного врача"
                )
        );
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Appointment search")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("C-10 API | Retrieving appointments for a specific day")
    public void getAllAppointmentOfDay() {
        PatientResponse p1 = entities.createPatient();
        PatientResponse p2 = entities.createPatient();
        PatientResponse p3 = entities.createPatient();


        AppointmentResponse a1 = entities.createAppointment(entities.buildAppointmentRequest(
                p1.getUuid(), serviceUuid, locationUuid, dateTime, "C-10. Список встреч на день"));
        AppointmentResponse a2 = entities.createAppointment(entities.buildAppointmentRequest(
                p2.getUuid(), serviceUuid, locationUuid, dateTime.plusHours(1), "C-10. Список встреч на день"));
        AppointmentResponse a3 = entities.createAppointment(entities.buildAppointmentRequest(
                p3.getUuid(), serviceUuid, locationUuid, dateTime.plusHours(2), "C-10. Список встреч на день"));

        AppointmentResponse nextDayAppointment = entities.createAppointment(entities.buildAppointmentRequest(
                p1.getUuid(), serviceUuid, locationUuid, dateTime.plusDays(1), "C-10. Список встреч на день"
        ));

        String forDate = entities.formatDateTime(dateTime);
        List<AppointmentResponse> list = getAllAppointments(forDate);

        assertAll(
                () -> assertAppointmentInList(list, a1, dateTime),
                () -> assertAppointmentInList(list, a2, dateTime.plusHours(1)),
                () -> assertAppointmentInList(list, a3, dateTime.plusHours(2)),
                () -> assertFalse(
                        containsAppointment(list, nextDayAppointment.getUuid()),
                        "Встреча на завтра не должна присутствовать в списке за выбранный день"
                )
        );
        ModelAssertions.assertThatModels(a1, a2);
        ModelAssertions.assertThatModels(a2, a3);
    }

    @Test
    @Tag("P1")
    @Tag("negative")
    @Feature("Appointment validation")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("C-11.1 API | Scheduling an appointment for an archived patient — reject")
    public void createAppointmentForArchivePatient() {
        PatientResponse patientResponse = entities.createPatient();

        new PatientSteps(requestSpecification)
                .deletePatient(patientResponse.getUuid(), "From testing");


        entities.removePatientFromCleanup(patientResponse.getUuid());

        CreateAppointmentRequest req = entities.buildAppointmentRequest(
                patientResponse.getUuid(),
                serviceUuid,
                locationUuid,
                dateTime,
                "C-11. Назначение встречи архивному пациенту — отказ"
        );

        String forDate = entities.formatDateTime(dateTime);
        Set<String> appointmentUuidsBefore = getPatientAppointmentUuidsForDate(forDate, patientResponse.getUuid());

        Response response = new CrudRequester(
                requestSpecification,
                AppointmentEndpoint.CREATE_OR_UPDATE,
                ResponseSpecs.anyStatus()
        )
                .create(req)
                .extract()
                .response();

        Set<String> appointmentUuidsAfter = getPatientAppointmentUuidsForDate(forDate, patientResponse.getUuid());
        appointmentUuidsAfter.stream()
                .filter(uuid -> !appointmentUuidsBefore.contains(uuid))
                .forEach(entities::registerAppointmentForCleanup);

        assertEquals(HttpStatus.SC_BAD_REQUEST, response.statusCode());
        String errorBody = response.asString();
        assertTrue(
                errorBody != null && !errorBody.isBlank(),
                "Ответ об ошибке не должен быть пустым"
        );

        assertEquals(
                appointmentUuidsBefore,
                appointmentUuidsAfter,
                "После отклонённого POST изменился список встреч архивного пациента"
        );
    }

    @Test
    @Tag("P1")
    @Tag("negative")
    @Feature("Appointment validation")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("C-11.2 API | Scheduling an appointment for a non-existent patient — reject")
    public void createAppointmentForNotBePatient() {
        String patientUUID = RandomData.randomUUID();

        CreateAppointmentRequest req = entities.buildAppointmentRequest(
                patientUUID,
                serviceUuid,
                locationUuid,
                dateTime,
                "C-11. Назначение встречи архивному/несуществующему пациенту — отказ"
        );

        String forDate = entities.formatDateTime(dateTime);
        Set<String> appointmentUuidsBefore = getPatientAppointmentUuidsForDate(forDate, patientUUID);

        String errorBody = new CrudRequester(
                requestSpecification,
                AppointmentEndpoint.CREATE_OR_UPDATE,
                ResponseSpecs.badRequest()
        )
                .create(req)
                .extract()
                .asString();

        assertTrue(
                errorBody != null && !errorBody.isBlank(),
                "Ответ об ошибке не должен быть пустым"
        );

        Set<String> appointmentUuidsAfter = getPatientAppointmentUuidsForDate(forDate, patientUUID);

        assertEquals(
                appointmentUuidsBefore,
                appointmentUuidsAfter,
                "После отклонённого POST изменился список встреч для UUID несуществующего пациента"
        );
    }


    private List<AppointmentResponse> getAllAppointments(String forDate) {
        return new SearchRequester(
                requestSpecification,
                AppointmentEndpoint.GET_ALL_FOR_DATE,
                ResponseSpecs.ok()
        )
                .search(Map.of("forDate", forDate))
                .extract()
                .as(new TypeRef<List<AppointmentResponse>>() {
                });
    }

    private Set<String> getPatientAppointmentUuidsForDate(String forDate, String patientUuid) {
        return Set.copyOf(getAllAppointments(forDate).stream()
                .filter(appointment -> appointment.getPatient() != null
                        && patientUuid.equals(appointment.getPatient().getUuid()))
                .map(AppointmentResponse::getUuid)
                .toList());
    }

    private boolean containsAppointment(
            List<AppointmentResponse> appointments,
            String appointmentUuid
    ) {
        return appointments.stream()
                .anyMatch(appointment -> appointmentUuid.equals(appointment.getUuid()));
    }

    private void assertAppointmentInList(
            List<AppointmentResponse> appointments,
            AppointmentResponse expected,
            ZonedDateTime expectedStart
    ) {
        AppointmentResponse actual = appointments.stream()
                .filter(appointment -> expected.getUuid().equals(appointment.getUuid()))
                .findFirst()
                .orElse(null);

        assertNotNull(
                actual,
                "Встреча " + expected.getUuid() + " не найдена в списке за выбранный день"
        );
        assertNotNull(actual.getPatient(), "В найденной встрече отсутствует пациент");

        assertAll(
                () -> assertEquals(
                        expected.getPatient().getUuid(),
                        actual.getPatient().getUuid(),
                        "В списке встреча привязана к другому пациенту"
                ),
                () -> assertEquals(
                        expectedStart.toInstant().toEpochMilli(),
                        actual.getStartDateTime(),
                        "startDateTime встречи из списка не совпадает с ожидаемой датой"
                )
        );
    }
}
