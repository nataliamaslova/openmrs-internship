
package org.openmrs.testing.api.appointment;

import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.RequestsSpecs;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.storage.SessionStorage;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.AppointmentConstants.C05_APPOINTMENT_TIME;
import static org.openmrs.testing.api.constants.AppointmentConstants.CONFLICT_PATIENT_DOUBLE_BOOKING;
import static org.openmrs.testing.api.constants.AppointmentConstants.CONFLICT_SERVICE_UNAVAILABLE;
import static org.openmrs.testing.api.constants.AppointmentConstants.DEFAULT_DURATION_MINUTES;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_SCHEDULED;
import static org.openmrs.testing.api.constants.AppointmentConstants.UNAVAILABLE_SERVICE_DAY;

public class AppointmentCreationTest extends BaseApiTest {

    // Поля тестового класса для очистки C-03.
    // Множество UUID можно безопасно пополнять из двух потоков.
    private final Set<String> c03AppointmentUuids = ConcurrentHashMap.newKeySet();
    private final Set<String> c03PatientUuids = new HashSet<>();
    private LocalDate c03AppointmentDate;

    // UUID используются методом очистки C-05.
    private String c05PatientUuid;
    private String c05ServiceUuid;
    private String c05AppointmentUuid;

    @AfterEach
    void cleanupConcurrentAppointments() {
        // Собрать UUID, полученные непосредственно из ответов POST.
        Set<String> appointmentUuidsToCancel =
                new HashSet<>(c03AppointmentUuids);

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // Поиск также помогает найти встречу, если сервер её создал,
        // но клиент не получил UUID в ответе.
        if (c03AppointmentDate != null) {
            String startDate = c03AppointmentDate.minusDays(1).toString();
            String endDate = c03AppointmentDate.plusDays(1).toString();

            for (String patientUuid : c03PatientUuids) {
                AppointmentSearchRequest searchRequest =
                        AppointmentSearchRequest.builder()
                                .patientUuid(patientUuid)
                                .startDate(startDate)
                                .endDate(endDate)
                                .build();

                appointmentSteps.searchAppointments(searchRequest).stream()
                        .filter(appointment ->
                                STATUS_SCHEDULED.equals(appointment.getStatus()))
                        .map(AppointmentResponse::getUuid)
                        .filter(uuid -> uuid != null && !uuid.isBlank())
                        .forEach(appointmentUuidsToCancel::add);
            }
        }

        appointmentUuidsToCancel.forEach(appointmentSteps::cancelAppointment);
    }

    @AfterEach
    void cleanupC05() {
        PatientSteps patientSteps =
                new PatientSteps(requestSpecification);

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        AppointmentServiceSteps serviceSteps =
                new AppointmentServiceSteps(requestSpecification);

        assertAll(
                "C-05 cleanup",
                () -> {
                    if (c05AppointmentUuid != null
                            && !c05AppointmentUuid.isBlank()) {
                        appointmentSteps.cancelAppointment(c05AppointmentUuid);
                    }
                },
                () -> {
                    if (c05PatientUuid != null
                            && !c05PatientUuid.isBlank()) {
                        patientSteps.deletePatient(
                                c05PatientUuid,
                                "C-05 API test cleanup"
                        );
                    }
                },
                () -> {
                    if (c05ServiceUuid != null
                            && !c05ServiceUuid.isBlank()) {
                        serviceSteps.deleteService(c05ServiceUuid);
                    }
                }
        );
    }

    @Test
    @PatientSession
    @DisplayName("C-01 Creating an appointment for an existing patient")
    public void createScheduledAppointmentForExistingPatientTest() {
        // Пациент создан расширением и будет архивирован после теста.
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ: подготовить запрос с данными, найденными на стенде.
        CreateAppointmentRequest expected =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-01 API autotest"
                );

        // ШАГ 1: проверить отсутствие конфликтов
        appointmentSteps.checkNoConflicts(expected);

        // ШАГ 2: создать встречу
        AppointmentResponse created = entities.createAppointment(expected);

        // ШАГ 3: проверить ответ на создание
        softly.assertThat(created.getUuid())
                .as("Appointment UUID")
                .isNotBlank();

        softly.assertThat(created.getStatus())
                .as("Appointment status after creation")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 4: получить созданную встречу по UUID
        AppointmentResponse actual =
                appointmentSteps.getAppointment(created.getUuid());

        // ШАГ 5: сравнить запрос с сохранённой встречей.
        // UUID берём из ответа POST, статус задаёт сервер.
        ModelAssertions.assertThatModels(expected, actual)
                .withExpectedValues(Map.of(
                        "uuid", created.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        softly.assertThat(actual.isVoided())
                .as("Appointment is not voided")
                .isFalse();

        // ШАГ 6: найти встречу по пациенту и диапазону дат
        LocalDate appointmentDate =
                OffsetDateTime.parse(expected.getStartDateTime()).toLocalDate();

        AppointmentSearchRequest searchRequest =
                AppointmentSearchRequest.builder()
                        .patientUuid(patient.getUuid())
                        .startDate(appointmentDate.minusDays(1).toString())
                        .endDate(appointmentDate.plusDays(1).toString())
                        .build();

        softly.assertThat(appointmentSteps.searchAppointments(searchRequest))
                .as("Search results contain the created appointment")
                .extracting(AppointmentResponse::getUuid)
                .contains(created.getUuid());

        // ПОСТШАГИ: entities очищает встречу, PatientSessionExtension архивирует пациента.
    }


    @Test
    @PatientSession
    @DisplayName("C-02 Patient double booking warning")
    public void patientDoubleBookingTest() {
        // Пациент создан расширением и будет архивирован после теста.
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ: подготовить запрос первой встречи.
        CreateAppointmentRequest firstRequest =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-02 first appointment"
                );

        // Первая встреча тоже должна быть без конфликтов.
        appointmentSteps.checkNoConflicts(firstRequest);

        // ШАГ 1: создать первую встречу.
        AppointmentResponse firstAppointment =
                entities.createAppointment(firstRequest);

        softly.assertThat(firstAppointment.getUuid())
                .as("First appointment UUID")
                .isNotBlank();

        softly.assertThat(firstAppointment.getStatus())
                .as("First appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 2: подготовить вторую встречу для того же пациента,
        // с теми же справочными данными и временным интервалом.
        CreateAppointmentRequest secondRequest =
                appointmentSteps.prepareScheduledAppointment(
                        firstRequest.getPatientUuid(),
                        firstRequest.getServiceUuid(),
                        firstRequest.getLocationUuid(),
                        firstRequest.getProviders().getFirst().getUuid(),
                        "C-02 second appointment"
                );

        secondRequest.setStartDateTime(firstRequest.getStartDateTime());
        secondRequest.setEndDateTime(firstRequest.getEndDateTime());

        // ШАГ 3: запросить конфликты для второй встречи.
        // Ожидается HTTP 200 с предупреждением о двойной записи.
        Response conflictsResponse =
                appointmentSteps.getAppointmentConflicts(secondRequest);

        List<String> conflictingAppointmentUuids =
                conflictsResponse.jsonPath().getList(
                        CONFLICT_PATIENT_DOUBLE_BOOKING + ".uuid",
                        String.class
                );

        softly.assertThat(conflictingAppointmentUuids)
                .as("Patient double booking warning references first appointment")
                .contains(firstAppointment.getUuid());

        // ШАГ 4: создать вторую встречу, несмотря на предупреждение.
        AppointmentResponse secondAppointment =
                entities.createAppointment(secondRequest);

        softly.assertThat(secondAppointment.getUuid())
                .as("Second appointment UUID")
                .isNotBlank()
                .isNotEqualTo(firstAppointment.getUuid());

        softly.assertThat(secondAppointment.getStatus())
                .as("Second appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 5: получить вторую встречу и сверить сохранённые данные.
        AppointmentResponse actualSecondAppointment =
                appointmentSteps.getAppointment(secondAppointment.getUuid());

        ModelAssertions.assertThatModels(secondRequest, actualSecondAppointment)
                .withExpectedValues(Map.of(
                        "uuid", secondAppointment.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        softly.assertThat(actualSecondAppointment.getStartDateTime())
                .as("Second appointment starts at the same time as the first")
                .isEqualTo(firstAppointment.getStartDateTime());

        softly.assertThat(actualSecondAppointment.getEndDateTime())
                .as("Second appointment ends at the same time as the first")
                .isEqualTo(firstAppointment.getEndDateTime());

        // ПОСТШАГИ: entities отменит обе встречи,
        // PatientSessionExtension архивирует пациента.
    }



    @Test
    @PatientSession(2)
    @DisplayName("C-03 Concurrent appointment booking")
    public void concurrentAppointmentBookingTest() throws Exception {
        // Пациентов создало расширение.
        PatientResponse firstPatient = SessionStorage.getPatient(1);
        PatientResponse secondPatient = SessionStorage.getPatient(2);

        // Сохранить UUID для поиска встреч при аварийной очистке.
        c03PatientUuids.add(firstPatient.getUuid());
        c03PatientUuids.add(secondPatient.getUuid());

        softly.assertThat(secondPatient.getUuid())
                .as("Second patient has a different UUID")
                .isNotEqualTo(firstPatient.getUuid());

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ: подготовить запрос первой встречи.
        CreateAppointmentRequest firstRequest =
                entities.prepareScheduledAppointmentRequest(
                        firstPatient.getUuid(),
                        "C-03 first appointment"
                );

        // Запомнить дату для поиска возможной встречи при очистке.
        c03AppointmentDate = OffsetDateTime
                .parse(firstRequest.getStartDateTime())
                .toLocalDate();

        // ПРЕДШАГ: подготовить вторую встречу на тот же слот
        // с теми же справочными данными и провайдером.
        CreateAppointmentRequest secondRequest =
                appointmentSteps.prepareScheduledAppointment(
                        secondPatient.getUuid(),
                        firstRequest.getServiceUuid(),
                        firstRequest.getLocationUuid(),
                        firstRequest.getProviders().getFirst().getUuid(),
                        "C-03 second appointment"
                );

        secondRequest.setStartDateTime(firstRequest.getStartDateTime());
        secondRequest.setEndDateTime(firstRequest.getEndDateTime());

        // Перед параллельным созданием обе встречи должны быть без конфликтов.
        appointmentSteps.checkNoConflicts(firstRequest);
        appointmentSteps.checkNoConflicts(secondRequest);

        // ШАГ 1: синхронизировать начало двух POST-запросов.
        CyclicBarrier barrier = new CyclicBarrier(2);

        AppointmentResponse firstCreated;
        AppointmentResponse secondCreated;

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<AppointmentResponse> firstFuture = executor.submit(
                    () -> createAppointmentAtBarrier(
                            firstRequest,
                            barrier,
                            c03AppointmentUuids
                    )
            );

            Future<AppointmentResponse> secondFuture = executor.submit(
                    () -> createAppointmentAtBarrier(
                            secondRequest,
                            barrier,
                            c03AppointmentUuids
                    )
            );

            firstCreated = firstFuture.get(60, TimeUnit.SECONDS);
            secondCreated = secondFuture.get(60, TimeUnit.SECONDS);
        }

        // ШАГ 2: проверить успешное создание обеих встреч.
        softly.assertThat(firstCreated.getUuid())
                .as("First appointment UUID")
                .isNotBlank();

        softly.assertThat(secondCreated.getUuid())
                .as("Second appointment UUID")
                .isNotBlank()
                .isNotEqualTo(firstCreated.getUuid());

        softly.assertThat(firstCreated.getStatus())
                .as("First appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        softly.assertThat(secondCreated.getStatus())
                .as("Second appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 3: получить встречи по UUID и сверить сохранённые данные.
        AppointmentResponse actualFirst =
                appointmentSteps.getAppointment(firstCreated.getUuid());

        AppointmentResponse actualSecond =
                appointmentSteps.getAppointment(secondCreated.getUuid());

        ModelAssertions.assertThatModels(firstRequest, actualFirst)
                .withExpectedValues(Map.of(
                        "uuid", firstCreated.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        ModelAssertions.assertThatModels(secondRequest, actualSecond)
                .withExpectedValues(Map.of(
                        "uuid", secondCreated.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        // Явно проверить условие сценария: обе встречи заняли один слот.
        softly.assertThat(actualFirst.getStartDateTime())
                .as("Both appointments have the same start time")
                .isEqualTo(actualSecond.getStartDateTime());

        softly.assertThat(actualFirst.getEndDateTime())
                .as("Both appointments have the same end time")
                .isEqualTo(actualSecond.getEndDateTime());

        // ШАГ 4: найти каждую встречу через поиск по своему пациенту.
        String startDate = c03AppointmentDate.minusDays(1).toString();
        String endDate = c03AppointmentDate.plusDays(1).toString();

        AppointmentSearchRequest firstSearchRequest =
                AppointmentSearchRequest.builder()
                        .patientUuid(firstPatient.getUuid())
                        .startDate(startDate)
                        .endDate(endDate)
                        .build();

        AppointmentSearchRequest secondSearchRequest =
                AppointmentSearchRequest.builder()
                        .patientUuid(secondPatient.getUuid())
                        .startDate(startDate)
                        .endDate(endDate)
                        .build();

        softly.assertThat(appointmentSteps.searchAppointments(firstSearchRequest))
                .as("First patient's search contains the first appointment")
                .extracting(AppointmentResponse::getUuid)
                .contains(firstCreated.getUuid());

        softly.assertThat(appointmentSteps.searchAppointments(secondSearchRequest))
                .as("Second patient's search contains the second appointment")
                .extracting(AppointmentResponse::getUuid)
                .contains(secondCreated.getUuid());

        // ПОСТШАГИ: @AfterEach отменит встречи,
        // PatientSessionExtension архивирует пациентов.
    }

    @Test
    @PatientSession
    @DisplayName("C-04 Create appointment with past date")
    public void createAppointmentWithPastDateTest() {
        // Пациент создан расширением и будет архивирован после теста.
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ: подготовить запрос встречи с данными, найденными на стенде.
        CreateAppointmentRequest request =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-04 API autotest"
                );

        // Генератор возвращает завтра в 10:00 UTC.
        // Сдвиг на два дня даёт вчера в то же время.
        OffsetDateTime pastStart = entities.createDateTime()
                .minusDays(2)
                .toOffsetDateTime();

        OffsetDateTime pastEnd =
                pastStart.plusMinutes(DEFAULT_DURATION_MINUTES);

        request.setStartDateTime(pastStart.toString());
        request.setEndDateTime(pastEnd.toString());

        // ШАГ 1: убедиться, что время начала действительно в прошлом.
        softly.assertThat(pastStart)
                .as("Appointment start time is in the past")
                .isBefore(OffsetDateTime.now(ZoneOffset.UTC));

        // ШАГ 2: создать встречу.
        AppointmentResponse created =
                entities.createAppointment(request);

        softly.assertThat(created.getUuid())
                .as("Created appointment UUID")
                .isNotBlank();

        softly.assertThat(created.getStatus())
                .as("Created appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 3: получить встречу по UUID.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(created.getUuid());

        // ШАГ 4: проверить сохранённые данные, включая дату в прошлом.
        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", created.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        softly.assertThat(actual.isVoided())
                .as("Appointment is not voided")
                .isFalse();

        // ПОСТШАГИ: entities отменит встречу,
        // PatientSessionExtension архивирует пациента.
    }

    @Test
    @PatientSession
    @DisplayName("C-05 Appointment service unavailable warning")
    public void appointmentServiceUnavailableTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        AppointmentServiceSteps serviceSteps =
                new AppointmentServiceSteps(requestSpecification);

        // ПРЕДШАГ 1: создать услугу с ограниченным расписанием.
        String locationUuid = entities.getFirstLocationUuid();
        String specialityUuid = serviceSteps.getFirstExistingSpecialityUuid();

        c05ServiceUuid = serviceSteps.createUnavailableService(
                specialityUuid,
                locationUuid
        );

        softly.assertThat(c05ServiceUuid)
                .as("Created appointment service UUID")
                .isNotBlank();

        serviceSteps.verifyServiceAvailability(c05ServiceUuid);

        // ПРЕДШАГ 2: получить активного провайдера и подготовить встречу.
        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        CreateAppointmentRequest request =
                appointmentSteps.prepareScheduledAppointment(
                        patient.getUuid(),
                        c05ServiceUuid,
                        locationUuid,
                        providerUuid,
                        "C-05 API autotest"
                );

        // Назначить встречу на следующий понедельник в 15:00:
        // расписание услуги заканчивается в 12:00.
        OffsetDateTime startDateTime = OffsetDateTime.now(ZoneOffset.UTC)
                .with(TemporalAdjusters.next(UNAVAILABLE_SERVICE_DAY))
                .with(C05_APPOINTMENT_TIME);

        OffsetDateTime endDateTime =
                startDateTime.plusMinutes(DEFAULT_DURATION_MINUTES);

        request.setStartDateTime(startDateTime.toString());
        request.setEndDateTime(endDateTime.toString());

        // ШАГ 1: проверить предупреждение о недоступности услуги.
        Response conflictsResponse =
                appointmentSteps.getAppointmentConflicts(request);

        List<String> conflictingServiceUuids =
                conflictsResponse.jsonPath().getList(
                        CONFLICT_SERVICE_UNAVAILABLE + ".service.uuid",
                        String.class
                );

        softly.assertThat(conflictingServiceUuids)
                .as("SERVICE_UNAVAILABLE contains the test service UUID")
                .contains(c05ServiceUuid);

        // ШАГ 2: создать встречу, несмотря на предупреждение.
        AppointmentResponse created =
                appointmentSteps.createAppointment(request);

        c05AppointmentUuid = created.getUuid();

        softly.assertThat(c05AppointmentUuid)
                .as("Created appointment UUID")
                .isNotBlank();

        // ШАГ 3: получить встречу и проверить сохранённые данные.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(c05AppointmentUuid);

        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", c05AppointmentUuid,
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        // ПОСТШАГИ: cleanupC05 отменяет встречу и удаляет услугу;
        // PatientSessionExtension очищает пациента.
    }

    // приватные хелперы
    private AppointmentResponse createAppointmentAtBarrier(
            CreateAppointmentRequest request,
            CyclicBarrier barrier,
            Set<String> appointmentUuids
    ) throws Exception {
        // Для параллельного запроса создаём отдельный экземпляр steps
        // с авторизованной спецификацией, как в текущем C-03.
        AppointmentSteps parallelSteps =
                new AppointmentSteps(RequestsSpecs.authAdminSpec());

        barrier.await(15, TimeUnit.SECONDS);

        AppointmentResponse created =
                parallelSteps.createAppointment(request);

        if (created.getUuid() != null && !created.getUuid().isBlank()) {
            appointmentUuids.add(created.getUuid());
        }

        return created;
    }
}
