
package org.openmrs.testing.api.appointment;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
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

@Epic("Appointments")
@Feature("Appointment creation")
@Tag("api")
public class AppointmentCreationTest extends BaseApiTest {

    private final Set<String> c03AppointmentUuids = ConcurrentHashMap.newKeySet();
    private final Set<String> c03PatientUuids = new HashSet<>();
    private LocalDate c03AppointmentDate;

    private String c05PatientUuid;
    private String c05ServiceUuid;
    private String c05AppointmentUuid;

    @AfterEach
    void cleanupConcurrentAppointments() {
        Set<String> appointmentUuidsToCancel =
                new HashSet<>(c03AppointmentUuids);

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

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
    @Tag("P0")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @PatientSession
    @DisplayName("C-01 API | Creating an appointment for an existing patient")
    public void createScheduledAppointmentForExistingPatientTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        CreateAppointmentRequest expected =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-01 API autotest"
                );

        appointmentSteps.checkNoConflicts(expected);

        AppointmentResponse created = entities.createAppointment(expected);

        softly.assertThat(created.getUuid())
                .as("Appointment UUID")
                .isNotBlank();

        softly.assertThat(created.getStatus())
                .as("Appointment status after creation")
                .isEqualTo(STATUS_SCHEDULED);

        AppointmentResponse actual =
                appointmentSteps.getAppointment(created.getUuid());

        ModelAssertions.assertThatModels(expected, actual)
                .withExpectedValues(Map.of(
                        "uuid", created.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        softly.assertThat(actual.isVoided())
                .as("Appointment is not voided")
                .isFalse();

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
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @PatientSession
    @DisplayName("C-02 API | Patient double booking warning")
    public void patientDoubleBookingTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        CreateAppointmentRequest firstRequest =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-02 first appointment"
                );

        appointmentSteps.checkNoConflicts(firstRequest);

        AppointmentResponse firstAppointment =
                entities.createAppointment(firstRequest);

        softly.assertThat(firstAppointment.getUuid())
                .as("First appointment UUID")
                .isNotBlank();

        softly.assertThat(firstAppointment.getStatus())
                .as("First appointment status")
                .isEqualTo(STATUS_SCHEDULED);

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

        AppointmentResponse secondAppointment =
                entities.createAppointment(secondRequest);

        softly.assertThat(secondAppointment.getUuid())
                .as("Second appointment UUID")
                .isNotBlank()
                .isNotEqualTo(firstAppointment.getUuid());

        softly.assertThat(secondAppointment.getStatus())
                .as("Second appointment status")
                .isEqualTo(STATUS_SCHEDULED);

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
    }


    @Test
    @Tag("P0")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @PatientSession(2)
    @DisplayName("C-03 API | Concurrent appointment booking")
    public void concurrentAppointmentBookingTest() throws Exception {
        PatientResponse firstPatient = SessionStorage.getPatient(1);
        PatientResponse secondPatient = SessionStorage.getPatient(2);

        c03PatientUuids.add(firstPatient.getUuid());
        c03PatientUuids.add(secondPatient.getUuid());

        softly.assertThat(secondPatient.getUuid())
                .as("Second patient has a different UUID")
                .isNotEqualTo(firstPatient.getUuid());

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        CreateAppointmentRequest firstRequest =
                entities.prepareScheduledAppointmentRequest(
                        firstPatient.getUuid(),
                        "C-03 first appointment"
                );

        c03AppointmentDate = OffsetDateTime
                .parse(firstRequest.getStartDateTime())
                .toLocalDate();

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

        appointmentSteps.checkNoConflicts(firstRequest);
        appointmentSteps.checkNoConflicts(secondRequest);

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

        softly.assertThat(actualFirst.getStartDateTime())
                .as("Both appointments have the same start time")
                .isEqualTo(actualSecond.getStartDateTime());

        softly.assertThat(actualFirst.getEndDateTime())
                .as("Both appointments have the same end time")
                .isEqualTo(actualSecond.getEndDateTime());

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
    }

    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-04 API | Create appointment with past date")
    public void createAppointmentWithPastDateTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        CreateAppointmentRequest request =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-04 API autotest"
                );

        OffsetDateTime pastStart = entities.createDateTime()
                .minusDays(2)
                .toOffsetDateTime();

        OffsetDateTime pastEnd =
                pastStart.plusMinutes(DEFAULT_DURATION_MINUTES);

        request.setStartDateTime(pastStart.toString());
        request.setEndDateTime(pastEnd.toString());

        softly.assertThat(pastStart)
                .as("Appointment start time is in the past")
                .isBefore(OffsetDateTime.now(ZoneOffset.UTC));

        AppointmentResponse created =
                entities.createAppointment(request);

        softly.assertThat(created.getUuid())
                .as("Created appointment UUID")
                .isNotBlank();

        softly.assertThat(created.getStatus())
                .as("Created appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        AppointmentResponse actual =
                appointmentSteps.getAppointment(created.getUuid());

        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", created.getUuid(),
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        softly.assertThat(actual.isVoided())
                .as("Appointment is not voided")
                .isFalse();
    }

    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-05 API | Appointment service unavailable warning")
    public void appointmentServiceUnavailableTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        AppointmentServiceSteps serviceSteps =
                new AppointmentServiceSteps(requestSpecification);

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

        OffsetDateTime startDateTime = OffsetDateTime.now(ZoneOffset.UTC)
                .with(TemporalAdjusters.next(UNAVAILABLE_SERVICE_DAY))
                .with(C05_APPOINTMENT_TIME);

        OffsetDateTime endDateTime =
                startDateTime.plusMinutes(DEFAULT_DURATION_MINUTES);

        request.setStartDateTime(startDateTime.toString());
        request.setEndDateTime(endDateTime.toString());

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

        AppointmentResponse created =
                appointmentSteps.createAppointment(request);

        c05AppointmentUuid = created.getUuid();

        softly.assertThat(c05AppointmentUuid)
                .as("Created appointment UUID")
                .isNotBlank();

        AppointmentResponse actual =
                appointmentSteps.getAppointment(c05AppointmentUuid);

        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", c05AppointmentUuid,
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);
    }


    private AppointmentResponse createAppointmentAtBarrier(
            CreateAppointmentRequest request,
            CyclicBarrier barrier,
            Set<String> appointmentUuids
    ) throws Exception {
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
