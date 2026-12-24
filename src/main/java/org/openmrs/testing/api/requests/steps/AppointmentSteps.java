package org.openmrs.testing.api.requests.steps;

import static org.openmrs.testing.api.constants.AppointmentConstants.DEFAULT_DURATION_MINUTES;
import static org.openmrs.testing.api.constants.AppointmentConstants.KIND_SCHEDULED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CANCELLED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CHECKED_IN;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_MISSED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_SCHEDULED;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.appointment_request.AppointmentProviderRequest;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.AppointmentStatusChangeRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_request.CreateRecurringAppointmentsRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringAppointmentResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import io.restassured.response.Response;
import org.openmrs.testing.common.helpers.StepLogger;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AppointmentSteps {

    private static final DateTimeFormatter STATUS_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");

    private final RequestSpecification requestSpecification;

    public AppointmentSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    // Подготовка данных для создания запланированной встречи

    public CreateAppointmentRequest prepareScheduledAppointment(
            String patientUuid,
            String serviceUuid,
            String locationUuid,
            String providerUuid,
            String comments
    ) {
        // Расчёт времени встречи по умолчанию
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC)
                .plusDays(3)
                .withHour(10)
                .withMinute(0)
                .truncatedTo(ChronoUnit.SECONDS);

        OffsetDateTime end =
                start.plusMinutes(DEFAULT_DURATION_MINUTES);

        // Формирование запроса из переданных справочных данных
        return CreateAppointmentRequest.builder()
                .patientUuid(patientUuid)
                .serviceUuid(serviceUuid)
                .locationUuid(locationUuid)
                .providers(List.of(
                        AppointmentProviderRequest.builder()
                                .uuid(providerUuid)
                                .build()
                ))
                .appointmentKind(KIND_SCHEDULED)
                .startDateTime(start.toString())
                .endDateTime(end.toString())
                .comments(comments)
                .build();
    }


    // Проверка отсутствия конфликтов: POST /appointments/conflicts
    // Ожидаемый статус: 204 No Content
    public void checkNoConflicts(CreateAppointmentRequest request) {
        StepLogger.log("Verify that the appointment has no conflicts", () -> {
            new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CHECK_CONFLICTS,
                    ResponseSpecs.noContent()
            ).execute(Map.of(), request);
        });
    }

    // Создание записи: POST /appointment
    // Ожидаемый статус: 200 OK
    public AppointmentResponse createAppointment(
            CreateAppointmentRequest request
    ) {
        return StepLogger.log("Create an appointment", () -> {
            return new CrudRequester(
                    requestSpecification,
                    AppointmentEndpoint.CREATE_OR_UPDATE,
                    ResponseSpecs.ok()
            )
                    .create(request)
                    .extract()
                    .as(AppointmentResponse.class);
        });
    }

    // Получение записи по UUID: GET /appointments/{uuid}
    // Ожидаемый статус: 200 OK
    public AppointmentResponse getAppointment(String appointmentUuid) {
        return StepLogger.log("Get appointment: " + appointmentUuid, () -> {
            return new CrudRequester(
                    requestSpecification,
                    AppointmentEndpoint.GET_BY_UUID,
                    ResponseSpecs.ok()
            )
                    .get(appointmentUuid)
                    .extract()
                    .as(AppointmentResponse.class);
        });
    }

    // Очистка созданной встречи
    public AppointmentResponse cancelAppointment(String appointmentUuid) {
        return changeAppointmentStatus(appointmentUuid, STATUS_CANCELLED);
    }

    public AppointmentResponse changeAppointmentStatus(String appointmentUuid, String targetStatus) {
        return StepLogger.log("Change appointment " + appointmentUuid + " status to: " + targetStatus, () -> {
            AppointmentStatusChangeRequest request = AppointmentStatusChangeRequest.builder()
                    .toStatus(targetStatus)
                    .onDate(OffsetDateTime.now(ZoneOffset.UTC).format(STATUS_DATE_FORMATTER))
                    .timeZone("UTC")
                    .build();

            return new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CHANGE_STATUS,
                    ResponseSpecs.ok()
            )
                    .execute(appointmentUuid, request)
                    .extract()
                    .as(AppointmentResponse.class);
        });
    }

    public void undoLastStatusChange(String appointmentUuid) {
        StepLogger.log("Undo the last status change for appointment: " + appointmentUuid, () -> {
            new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.UNDO_STATUS_CHANGE,
                    ResponseSpecs.ok()
            ).execute(appointmentUuid, null);
        });
    }
    // Поиск созданной встречи
    public List<AppointmentResponse> searchAppointments(
            AppointmentSearchRequest searchRequest
    ) {
        return StepLogger.log("Search appointments", () -> {
            return new SearchRequester(
                    requestSpecification,
                    AppointmentEndpoint.SEARCH,
                    ResponseSpecs.ok()
            )
                    .search(searchRequest)
                    .extract()
                    .jsonPath()
                    .getList("", AppointmentResponse.class);
        });
    }

    public AppointmentResponse findByPatientServiceAndStartTime(
            String patientUuid,
            String serviceUuid,
            LocalDateTime startDateTime
    ) {
        LocalDate date = startDateTime.toLocalDate();

        AppointmentSearchRequest searchRequest =
                AppointmentSearchRequest.builder()
                        .patientUuid(patientUuid)
                        .startDate(date.minusDays(1).toString())
                        .endDate(date.plusDays(1).toString())
                        .build();

        long expectedStart = startDateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();

        List<AppointmentResponse> matches = searchAppointments(searchRequest)
                .stream()
                .filter(appointment -> appointment.getPatient() != null)
                .filter(appointment ->
                        patientUuid.equals(appointment.getPatient().getUuid()))
                .filter(appointment -> appointment.getService() != null)
                .filter(appointment ->
                        serviceUuid.equals(appointment.getService().getUuid()))
                .filter(appointment ->
                        Objects.equals(appointment.getStartDateTime(), expectedStart))
                .toList();

        if (matches.size() != 1) {
            throw new IllegalStateException(
                    "Ожидалась одна встреча для пациента, услуги и времени, найдено: "
                            + matches.size()
            );
        }

        String appointmentUuid = matches.getFirst().getUuid();

        if (appointmentUuid == null || appointmentUuid.isBlank()) {
            throw new IllegalStateException(
                    "У найденной встречи отсутствует UUID"
            );
        }

        return getAppointment(appointmentUuid);
    }

    // Получение информации о конфликтах при создании встречи
    public Response getAppointmentConflicts(CreateAppointmentRequest request) {
        return StepLogger.log("Get appointment conflicts", () -> {
            return new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CHECK_CONFLICTS,
                    ResponseSpecs.ok()
            )
                    .execute(Map.of(), request)
                    .extract()
                    .response();
        });
    }

    /**
     * Создаёт серию повторяющихся встреч.
     */
    public List<RecurringAppointmentResponse> createRecurringAppointments(
            CreateRecurringAppointmentsRequest request) {

        return StepLogger.log("Create recurring appointments", () -> {
            return new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CREATE_RECURRING,
                    ResponseSpecs.ok()
            )
                    .execute(Map.of(), request)
                    .extract()
                    .jsonPath()
                    .getList("", RecurringAppointmentResponse.class);
        });
    }

    // Cмена статус созданной встречи на MISSED
    public AppointmentResponse changeStatusOnMissed(String appointmentUUID, String date){
        return StepLogger.log("Change appointment " + appointmentUUID + " status to Missed on: " + date, () -> {
            AppointmentStatusChangeRequest request =
                    AppointmentStatusChangeRequest.builder()
                            .toStatus(STATUS_MISSED)
                            .onDate(date)
                            .timeZone("UTC")
                            .build();

            return new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CHANGE_STATUS,
                    ResponseSpecs.ok()
            )
                    .execute(appointmentUUID, request)
                    .extract()
                    .as(AppointmentResponse.class);
        });
    }

    // Cмена статус созданной встречи на SCHEDULED
    public AppointmentResponse changeStatusOnScheduled(String appointmentUUID, String date){
        return StepLogger.log("Change appointment " + appointmentUUID + " status to Scheduled on: " + date, () -> {
            AppointmentStatusChangeRequest request =
                    AppointmentStatusChangeRequest.builder()
                            .toStatus(STATUS_SCHEDULED)
                            .onDate(date)
                            .timeZone("UTC")
                            .build();

            return new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CHANGE_STATUS,
                    ResponseSpecs.ok()
            )
                    .execute(appointmentUUID, request)
                    .extract()
                    .as(AppointmentResponse.class);
        });
    }

    // Cмена статус созданной встречи на CheckIn
    public AppointmentResponse changeStatusOnCheckIn (String appointmentUUID, String date){
        return StepLogger.log("Change appointment " + appointmentUUID + " status to Checked in on: " + date, () -> {
            AppointmentStatusChangeRequest request =
                    AppointmentStatusChangeRequest.builder()
                            .toStatus(STATUS_CHECKED_IN)
                            .onDate(date)
                            .timeZone("UTC")
                            .build();

            return new ActionRequester(
                    requestSpecification,
                    AppointmentEndpoint.CHANGE_STATUS,
                    ResponseSpecs.ok()
            )
                    .execute(appointmentUUID, request)
                    .extract()
                    .as(AppointmentResponse.class);
        });
    }

    public List<AppointmentResponse> findAllByPatient(String patientUuid) {
        AppointmentSearchRequest request = AppointmentSearchRequest.builder()
                .patientUuid(patientUuid)
                .startDate(LocalDate.now().minusYears(1).toString())
                .endDate(LocalDate.now().plusYears(1).toString())
                .build();

        return searchAppointments(request).stream()
                .filter(a -> a.getPatient() != null
                        && patientUuid.equals(a.getPatient().getUuid()))
                .toList();
    }




}

