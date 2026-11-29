package org.openmrs.testing.api.requests.steps;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.appointment_request.*;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringAppointmentResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import io.restassured.response.Response;
import java.time.format.DateTimeFormatter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

public class AppointmentSteps {

    // TODO: заменить на реальные UUID справочников OpenMRS
    // или TestDataFactory после слияния соответствующего PR
    private static final String SERVICE_UUID = "4ec5c4fe-cfe0-48ff-9e4d-2f201078feae";
    private static final String LOCATION_UUID = "44c3efb0-2583-4c80-a79e-1f756a03c0a1";
    private static final String PROVIDER_UUID = "705f5791-07a7-44b8-932f-a81f3526fc98";
    private static final DateTimeFormatter STATUS_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");

    private final RequestSpecification requestSpecification;

    public AppointmentSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    // Подготовка данных для создания запланированной встречи
    public CreateAppointmentRequest prepareScheduledAppointment(
            String patientUuid
    ) {
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC)
                .plusDays(3)
                .withHour(10)
                .withMinute(0)
                .truncatedTo(ChronoUnit.SECONDS);

        OffsetDateTime end = start.plusMinutes(20);

        return CreateAppointmentRequest.builder()
                .patientUuid(patientUuid)
                .serviceUuid(SERVICE_UUID)
                .locationUuid(LOCATION_UUID)
                .providers(List.of(
                        AppointmentProviderRequest.builder()
                                .uuid(PROVIDER_UUID)
                                .build()
                ))
                .appointmentKind("Scheduled")
                .startDateTime(start.toString())
                .endDateTime(end.toString())
                .comments("C-01 API autotest")
                .build();
    }

    // Проверка отсутствия конфликтов: POST /appointments/conflicts
    // Ожидаемый статус: 204 No Content
    public void checkNoConflicts(CreateAppointmentRequest request) {
        new ActionRequester(
                requestSpecification,
                AppointmentEndpoint.CHECK_CONFLICTS,
                ResponseSpecs.noContent()
        ).execute(Map.of(), request);
    }

    // Создание записи: POST /appointment
    // Ожидаемый статус: 200 OK
    public AppointmentResponse createAppointment(
            CreateAppointmentRequest request
    ) {
        return new CrudRequester(
                requestSpecification,
                AppointmentEndpoint.CREATE_OR_UPDATE,
                ResponseSpecs.ok()
        )
                .create(request)
                .extract()
                .as(AppointmentResponse.class);
    }

    // Получение записи по UUID: GET /appointments/{uuid}
    // Ожидаемый статус: 200 OK
    public AppointmentResponse getAppointment(String appointmentUuid) {
        return new CrudRequester(
                requestSpecification,
                AppointmentEndpoint.GET_BY_UUID,
                ResponseSpecs.ok()
        )
                .get(appointmentUuid)
                .extract()
                .as(AppointmentResponse.class);
    }

    // Очистка созданной встречи
    public AppointmentResponse cancelAppointment(String appointmentUuid) {

        AppointmentStatusChangeRequest request =
                AppointmentStatusChangeRequest.builder()
                        .toStatus("Cancelled")
                        .onDate(OffsetDateTime.now(ZoneOffset.UTC).format(STATUS_DATE_FORMATTER))                        .timeZone("UTC")
                        .build();

        return new ActionRequester(
                requestSpecification,
                AppointmentEndpoint.CHANGE_STATUS,
                ResponseSpecs.ok()
        )
                .execute(appointmentUuid, request)
                .extract()
                .as(AppointmentResponse.class);
    }

    // Поиск созданной встречи
    public List<AppointmentResponse> searchAppointments(
            AppointmentSearchRequest searchRequest
    ) {
        return new SearchRequester(
                requestSpecification,
                AppointmentEndpoint.SEARCH,
                ResponseSpecs.ok()
        )
                .search(searchRequest)
                .extract()
                .jsonPath()
                .getList("", AppointmentResponse.class);
    }

    // Получение информации о конфликтах при создании встречи
    public Response getAppointmentConflicts(CreateAppointmentRequest request) {
        return new ActionRequester(
                requestSpecification,
                AppointmentEndpoint.CHECK_CONFLICTS,
                ResponseSpecs.ok()
        )
                .execute(Map.of(), request)
                .extract()
                .response();
    }

    /**
     * Создаёт серию повторяющихся встреч.
     */
    public List<RecurringAppointmentResponse> createRecurringAppointments(
            CreateRecurringAppointmentsRequest request) {

        return new ActionRequester(
                requestSpecification,
                AppointmentEndpoint.CREATE_RECURRING,
                ResponseSpecs.ok()
        )
                .execute(Map.of(), request)
                .extract()
                .jsonPath()
                .getList("", RecurringAppointmentResponse.class);
    }

}

