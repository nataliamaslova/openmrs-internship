package org.openmrs.testing.api.visits;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.Concept;
import org.openmrs.testing.api.EncounterType;
import org.openmrs.testing.api.constants.ApiErrorMessage;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.models.appointment_request.AppointmentStatusChangeRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;

import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.encounter_request.CreateDiagnosisRequest;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_request.CreateOrderRequest;
import org.openmrs.testing.api.models.encounter_request.DiagnosisRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterObservationRequest;
import org.openmrs.testing.api.models.encounter_response.CareSettingListResponse;
import org.openmrs.testing.api.models.encounter_response.DiagnosesResponse;
import org.openmrs.testing.api.models.encounter_response.DoseUnitsListResponse;
import org.openmrs.testing.api.models.encounter_response.DrugsListResponse;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.encounter_response.OrderFrequencyListResponse;
import org.openmrs.testing.api.models.encounter_response.OrderResponse;
import org.openmrs.testing.api.models.encounter_response.OrderTypeListResponse;
import org.openmrs.testing.api.models.encounter_response.ProviderListResponse;
import org.openmrs.testing.api.models.encounter_response.RouteListResponse;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.ErrorDetails;
import org.openmrs.testing.api.models.error_response.FieldError;

import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.reference_response.ProviderResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.EncounterEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.OrderEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.VisitEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;

import org.openmrs.testing.api.requests.skeleton.requesters.ReferenceRequester;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.annotations.AppointmentSession;
import org.openmrs.testing.common.annotations.PatientSession;

import org.openmrs.testing.common.annotations.VisitSession;
import org.openmrs.testing.storage.SessionStorage;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CHECKED_IN;

public class VisitsCreationTest extends BaseApiTest{

    private String visitTypeUuid;
    private PatientResponse patientResponse;
    private AppointmentResponse appointment;
    private VisitResponse visitResponse;
    private String locationUuid;
    private String visitStart;
    private ZonedDateTime zonedDateTimeAppointment;
    private String dateNow;

    private void loadSessionData() {
        patientResponse = SessionStorage.getPatient();
        appointment = SessionStorage.getAppointment();
        visitResponse = SessionStorage.getVisit();
    }

    private void loadTestData(){
        locationUuid = appointment.getLocation().getUuid();
        Long data = appointment.getStartDateTime();
        zonedDateTimeAppointment = Instant.ofEpochMilli(data)
                        .atZone(ZoneOffset.UTC);
        visitStart = entities.formatDateTime(zonedDateTimeAppointment);
        dateNow = ZonedDateTime.now(ZoneOffset.UTC)
                .minusMinutes(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"));

    }

    private CreateVisitRequest getCreateVisitRequest(String startDatetime){
        return CreateVisitRequest.builder()
                .visitType(visitTypeUuid)
                .patient(patientResponse.getUuid())
                .startDatetime(startDatetime)
                .location(locationUuid)
                .build();
    }


    @BeforeEach
    void setUpReferenceData() {
        visitTypeUuid = entities.getFirstVisitTypeUuid();
    }

    @Test
    @DisplayName("D-1. Открытие визита по назначенной встрече: отметка о прибытии пациента переводит встречу в CheckedIn;")
    @Tag("positive")
    @Tag("critical")
    @PatientSession
    @AppointmentSession
    @VisitSession
    public void openVisitOnAppointment() {
        loadSessionData();
        loadTestData();

        assertEquals("Scheduled", appointment.getStatus(),
                "Новая встреча должна иметь статус Scheduled");

        AppointmentStatusChangeRequest appointmentNewStatus = AppointmentStatusChangeRequest.builder()
                .toStatus("CheckedIn")
                .onDate(dateNow)
                .timeZone("Europe/Moscow")
                .build();

         AppointmentResponse actualAppointment = new ActionRequester(
                 requestSpecification,
                 AppointmentEndpoint.CHANGE_STATUS,
                 ResponseSpecs.ok())
                 .execute(appointment.getUuid(), appointmentNewStatus)
                 .extract()
                 .as(AppointmentResponse.class);

         ModelAssertions.assertThatModels(appointmentNewStatus, actualAppointment).match(softly);

     VisitResponse visitResponseAfterChangeStatus = new CrudRequester(
             requestSpecification,
             VisitEndpoint.GET_BY_UUID,
             ResponseSpecs.ok())
             .get(visitResponse.getUuid()).extract().as(VisitResponse.class);

        // Проверка сохраненных данных
        assertAll(
                () -> assertNotNull(actualAppointment.getPatient(),
                        "В ответе status-change отсутствует пациент"),
                () -> assertNotNull(visitResponseAfterChangeStatus.getPatient(),
                        "В ответе GET визита отсутствует пациент"),
                () -> assertEquals(
                        "CheckedIn", actualAppointment.getStatus(),
                        "Статус не совпадает с ожидаемым CheckedIn"),
                () -> assertEquals(
                        patientResponse.getUuid(), visitResponse.getPatient().getUuid(),
                "UUIDы пациента не совпадают"),
                () -> assertEquals(
                        visitResponse.getPatient().getUuid(), visitResponseAfterChangeStatus.getPatient().getUuid(),
                        "UUID пациентов не совпадают"
                ),
                () -> assertEquals(visitResponse.getStartDatetime(), visitResponseAfterChangeStatus.getStartDatetime(),
                        "Время визитов не совпадает"),
                () -> assertEquals(visitResponse.getVisitType().getUuid(),
                        visitResponseAfterChangeStatus.getVisitType().getUuid(),
                        "UUID типа визита не совпадает"),
                () -> assertEquals(visitResponse.getUuid(), visitResponseAfterChangeStatus.getUuid(),
                    "UUIDы визитов не совпадают"),
                () -> assertEquals(actualAppointment.getPatient().getUuid(),
                        visitResponseAfterChangeStatus.getPatient().getUuid(),
                        "UUIDы пациентов не совпадают")
        );

    }

    @Test
    @DisplayName("D-2.1 Запись результатов приёма (наблюдения)")
    @Tag("positive")
    @Tag("critical")
    @PatientSession
    @AppointmentSession
    @VisitSession
    public void createVitals(){
        loadSessionData();
        loadTestData();

        EncounterObservationRequest encounterObservationRequest = EncounterObservationRequest.builder()
                .value(75.0)
                .concept(entities.conceptUuid(Concept.PULSE))
                .build();

        // создаем vitals
        List<EncounterObservationRequest> encounterObservationRequestList = new ArrayList<>();
        encounterObservationRequestList.add(encounterObservationRequest);


        CreateEncounterRequest vitalsRequest = CreateEncounterRequest.builder()
                .patient(patientResponse.getUuid())
                .visit(visitResponse.getUuid())
                .encounterType(entities.encounterTypeUuid(EncounterType.VITALS))
                .encounterDatetime(entities.formatDateTime(ZonedDateTime.now(ZoneOffset.UTC))).location(locationUuid)
                .obs(encounterObservationRequestList)
                .build();

        EncounterResponse vitalsResponse = new CrudRequester(
                requestSpecification,
                EncounterEndpoint.CREATE,
                ResponseSpecs.created())
                .create(vitalsRequest)
                .extract().as(EncounterResponse.class);

        softly.assertThat(vitalsRequest.getPatient()).isEqualTo(vitalsResponse.getPatient().getUuid());
        softly.assertThat(vitalsRequest.getVisit()).isEqualTo(vitalsResponse.getVisit().getUuid());
        softly.assertThat(vitalsRequest.getEncounterType()).isEqualTo(vitalsResponse.getEncounterType().getUuid());
        softly.assertThat(vitalsRequest.getLocation()).isEqualTo(vitalsResponse.getLocation().getUuid());
        softly.assertThat(vitalsRequest.getObs().size()).isEqualTo(vitalsResponse.getObs().size());

    }


    @Test
    @DisplayName("D-2.2 Запись результатов приёма (диагноз)")
    @Tag("positive")
    @Tag("critical")
    @PatientSession
    @AppointmentSession
    @VisitSession
    public void createDiagnose(){
        loadSessionData();
        loadTestData();

        CreateEncounterRequest visitNoteRequest = CreateEncounterRequest.builder()
                .patient(patientResponse.getUuid())
                .visit(visitResponse.getUuid())
                .encounterType(entities.encounterTypeUuid(EncounterType.VISIT_NOTE))
                .encounterDatetime(entities.formatDateTime(ZonedDateTime.now(ZoneOffset.UTC))).location(locationUuid)
                .obs(List.of())
                .build();


        EncounterResponse visitNoteResponse = new CrudRequester(
                requestSpecification,
                EncounterEndpoint.CREATE,
                ResponseSpecs.created())
                .create(visitNoteRequest)
                .extract().as(EncounterResponse.class);

        ModelAssertions.assertThatModels(visitNoteRequest, visitNoteResponse);

        // создаем Диагноз
        DiagnosisRequest diagnosisRequest = DiagnosisRequest.builder()
                .nonCoded("D-2. Запись результатов приёма (наблюдения, диагноз, назначения) — сохранение")
                .build();
        CreateDiagnosisRequest createDiagnosisRequest = CreateDiagnosisRequest.builder()
                .patient(patientResponse.getUuid())
                .encounter(visitNoteResponse.getUuid())
                .diagnosis(diagnosisRequest)
                .certainty("PROVISIONAL")
                .condition(null)
                .rank(1)
                .build();

        DiagnosesResponse diagnosesResponse = new CrudRequester(
                requestSpecification,
                EncounterEndpoint.CREATE_DIAGNOSIS,
                ResponseSpecs.created())
                .create(createDiagnosisRequest)
                .extract().as(DiagnosesResponse.class);

        ModelAssertions.assertThatModels(createDiagnosisRequest, diagnosesResponse).match(softly);

    }

    @Test
    @DisplayName("D-2.3 Запись результатов приёма (назначения)")
    @Tag("positive")
    @Tag("critical")
    @PatientSession
    @AppointmentSession
    @VisitSession
    public void createPurpose(){
        loadSessionData();
        loadTestData();

        // создаем Назначения
        ProviderListResponse providerListResponse = new ReferenceRequester(
                requestSpecification,
                ReferenceEndpoint.PROVIDERS,
                ResponseSpecs.ok())
                .read()
                .extract().as(ProviderListResponse.class);
        ProviderResponse adminProvider =
                providerListResponse.getResults().stream()
                        .filter(provider -> "admin - Super User".equals(provider.getDisplay()))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError(
                                "Provider с display 'admin - Super User' не найден"
                        ));

        String providerUuid = adminProvider.getUuid();


        OrderTypeListResponse orderTypeListResponse =
                new ReferenceRequester(requestSpecification, ReferenceEndpoint.ORDER_TYPES, ResponseSpecs.ok())
                        .read()
                        .extract().as(OrderTypeListResponse.class);

        String drugOrderTypeUuid = orderTypeListResponse.getResults().stream()
                .filter(orderType ->
                        "Drug Order".equals(orderType.getDisplay())
                )
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "OrderType 'Drug Order' не найден"
                ))
                .getUuid();

        CareSettingListResponse careSettingListResponse =
                new ReferenceRequester(
                        requestSpecification,
                        ReferenceEndpoint.CARE_SETTINGS,
                        ResponseSpecs.ok()
                )
                        .read()
                        .extract()
                        .as(CareSettingListResponse.class);

        String careSetting =  careSettingListResponse.getResults().stream()
                .filter(orderType ->
                        "Outpatient".equals(orderType.getDisplay())
                )
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "care Setting 'Outpatient' не найден"
                ))
                .getUuid();

        DrugsListResponse drugsListResponse = new ReferenceRequester(requestSpecification, ReferenceEndpoint.DRUGS,
                ResponseSpecs.ok())
                .read(Map.of("q", "Paracetamol"))
                .extract().as(DrugsListResponse.class);

        String drugUuid = drugsListResponse.getResults().stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Drug 'Paracetamol' не найден"
                ))
                .getUuid();

        DoseUnitsListResponse doseUnitsListResponse = new ReferenceRequester(requestSpecification,
                ReferenceEndpoint.CONCEPTS, ResponseSpecs.ok())
                .read(Map.of("q", "Tablet"))
                .extract().as(DoseUnitsListResponse.class);

        String doseUnitsConceptUuid = doseUnitsListResponse.getResults().stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Dose Unit 'Tablet' не найден"
                ))
                .getUuid();

        RouteListResponse routeListResponse = new ReferenceRequester(requestSpecification, ReferenceEndpoint.CONCEPTS,
                ResponseSpecs.ok())
                .read(Map.of("q", "Oral"))
                .extract().as(RouteListResponse.class);

        String routeConceptUuid = routeListResponse.getResults().stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Route 'Oral' не найден"
                ))
                .getUuid();

        OrderFrequencyListResponse orderFrequencyListResponse = new ReferenceRequester(
                requestSpecification, ReferenceEndpoint.ORDER_FREQUENCIES, ResponseSpecs.ok()
        ).read().extract().as(OrderFrequencyListResponse.class);

        String orderFrequencyUuid = orderFrequencyListResponse.getResults().stream()
                .findFirst()
                .orElseThrow()
                .getUuid();

        EncounterResponse encounter = getVisitNoteResponse(getVisitNoteRequest());


        CreateOrderRequest orderRequest = CreateOrderRequest.builder()
                .patient(patientResponse.getUuid())
                .encounter(encounter.getUuid())
                .orderer(providerUuid)
                .orderType(drugOrderTypeUuid)
                .careSetting(careSetting)
                .type("drugorder")
                .drug(drugUuid)
                .dosingType("org.openmrs.SimpleDosingInstructions")
                .dose(1.0)
                .doseUnits(doseUnitsConceptUuid)
                .route(routeConceptUuid)
                .frequency(orderFrequencyUuid)
                .quantity(10.0)
                .quantityUnits(doseUnitsConceptUuid)
                .numRefills(0)
                .action("NEW")
                .urgency("ROUTINE")
                .dateActivated(encounter.getEncounterDatetime())
                .build();

        OrderResponse orderResponse = new CrudRequester(requestSpecification, OrderEndpoint.CREATE, ResponseSpecs.created())
                .create(orderRequest).extract().as(OrderResponse.class);

        ModelAssertions.assertThatModels(orderRequest, orderResponse).match(softly);

    }

    @Test
    @DisplayName("D-3. Закрытие визита НЕ меняет статус встречи")
    @Tag("positive")
    @Tag("critical")
    public void closeVisitNonChangeStatusAppointment(){
        PatientResponse patientResponse1 = entities.createPatient();

        ZonedDateTime dateNowZoneDate = ZonedDateTime.now(ZoneOffset.UTC);

        CreateAppointmentRequest appointmentRequest = entities.buildAppointmentRequest(
                patientResponse1.getUuid(),
                entities.getFirstAppointmentServiceUuid(),
                locationUuid,
                dateNowZoneDate,
                "Comments"
        );
        AppointmentResponse appointmentResponseBefore = new AppointmentSteps(requestSpecification)
                .createAppointment(appointmentRequest);

        VisitSteps visitSteps = new VisitSteps(requestSpecification);
        CreateVisitRequest visitRequest = CreateVisitRequest.builder()
                    .visitType(visitTypeUuid)
                    .patient(patientResponse1.getUuid())
                    .startDatetime(dateNow)
                    .location(locationUuid)
                    .build();
        VisitResponse visitResponse1 = visitSteps.createVisit(visitRequest);

        String appointmentBeforeCloseVisit =  appointmentResponseBefore.getStatus();

        VisitResponse closeVisit = visitSteps.closeVisit(visitResponse1.getUuid(), dateNow);

        AppointmentResponse appointmentResponseAfter = new AppointmentSteps(requestSpecification)
                .getAppointment(appointmentResponseBefore.getUuid());

        String appointmentAfterCloseVisit =  appointmentResponseAfter.getStatus();

        softly.assertThat(closeVisit.isVoided()).isFalse();
        softly.assertThat(appointmentBeforeCloseVisit).isEqualTo(appointmentAfterCloseVisit);

        new AppointmentSteps(requestSpecification).cancelAppointment(appointmentResponseAfter.getUuid());
        new PatientSteps(requestSpecification).deletePatient(patientResponse1.getUuid(), "Test");

    }

    @Test
    @DisplayName("D-4. Пересечение визитов")
    @Tag("negative")
    @Tag("critical")
    @PatientSession
    @AppointmentSession
    public void overlappingVisits(){
        patientResponse = SessionStorage.getPatient();
        appointment = SessionStorage.getAppointment();
        loadTestData();
        VisitSteps visitSteps = new VisitSteps(requestSpecification);
        String shareDateStart = dateNow;

        CreateVisitRequest visitRequest1 = CreateVisitRequest.builder()
                .visitType(entities.getFirstVisitTypeUuid())
                .patient(patientResponse.getUuid())
                .startDatetime(shareDateStart)
                .location(locationUuid)
                .build();
        VisitResponse visit1 = visitSteps.createVisit(visitRequest1);
        ApiErrorResponse visit2 = new CrudRequester(
                requestSpecification,
                VisitEndpoint.CREATE,
                ResponseSpecs.badRequest()
        )
                .create(visitRequest1)
                .extract()
                .as(ApiErrorResponse.class);

        ErrorDetails error = visit2.getError();
        assertNotNull(error, "Тело ошибки не содержит поле 'error'");

        List<FieldError> startDatetimeErrors = error.getStartDatetimeErrors();
        assertFalse(startDatetimeErrors.isEmpty(),
                "Ожидалась ошибка в поле startDatetime, но её нет. Полный ответ: " + error.describe());

        FieldError firstError = startDatetimeErrors.get(0);

        assertAll(
                () -> assertEquals(
                        "Invalid Submission",
                        error.getMessage(),
                        "Сообщение верхнего уровня не 'Invalid Submission'"
                ),
                () -> assertEquals(
                        "webservices.rest.error.invalid.submission",
                        error.getCode(),
                        "Код ошибки верхнего уровня не совпадает"
                ),
                () -> assertEquals(
                        "Visit.visitCannotOverlapAnotherVisitOfTheSamePatient",
                        firstError.getCode(),
                        "Код fieldError не совпадает"
                ),
                () -> assertEquals(
                        ApiErrorMessage.VISIT_OVERLAPS_ANOTHER_VISIT,
                        firstError.getMessage(),
                        "Текст ошибки в fieldErrors['startDatetime'] не совпадает с ожидаемым"
                )
        );

        visitSteps.deleteVisit(visit1.getUuid(), "Clean");

    }


    @Test
    @DisplayName("D-5.1 При Missed-встрече визит создаётся, а переход в CheckedIn возвращает ошибку")
    @Tag("negative")
    @Tag("critical")
    @PatientSession
    public void createVisitAndCheckInMissedAppointment() {
        PatientResponse patient = SessionStorage.getPatient();

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

        ZonedDateTime appointmentStart = ZonedDateTime.now(ZoneOffset.UTC);

        String startDateTime = appointmentStart.format(formatter);
        String endDateTime = appointmentStart.plusMinutes(1).format(formatter);

        // Создаём встречу.
        CreateAppointmentRequest createAppointmentRequest =
                CreateAppointmentRequest.builder()
                        .patientUuid(patient.getUuid())
                        .serviceUuid(entities.getFirstAppointmentServiceUuid())
                        .locationUuid(entities.getFirstLocationUuid())
                        .startDateTime(startDateTime)
                        .endDateTime(endDateTime)
                        .appointmentKind("Scheduled")
                        .comments("D-5. Отметка «пациент не явился» — встреча переходит в Missed")
                        .dateAppointmentScheduled(startDateTime)
                        .build();

        AppointmentResponse appointmentResponse =
                entities.createAppointment(createAppointmentRequest);

        assertNotNull(
                appointmentResponse.getUuid(),
                "В ответе на создание встречи отсутствует uuid"
        );

        // Переводим встречу в Missed.
        AppointmentResponse appointmentMissed =
                entities.changeStatusMissed(appointmentResponse.getUuid());

        softly.assertThat(appointmentMissed.getStatus())
                .as("Встреча не была переведена в статус Missed")
                .isEqualTo(AppointmentConstants.STATUS_MISSED);

        // Первый запрос сценария интерфейса: создание визита.
        CreateVisitRequest visitRequest = CreateVisitRequest.builder()
                .patient(patient.getUuid())
                .visitType(visitTypeUuid)
                .startDatetime(startDateTime)
                .location(appointmentMissed.getLocation().getUuid())
                .build();

        VisitResponse visitResponse = new CrudRequester(
                requestSpecification,
                VisitEndpoint.CREATE,
                ResponseSpecs.created()
        )
                .create(visitRequest)
                .extract()
                .as(VisitResponse.class);

        assertNotNull(
                visitResponse.getUuid(),
                "В ответе на создание визита отсутствует uuid"
        );

        // Второй запрос сценария интерфейса: попытка перевести Missed в CheckedIn.
        AppointmentStatusChangeRequest checkInRequest =
                AppointmentStatusChangeRequest.builder()
                        .toStatus(STATUS_CHECKED_IN)
                        .onDate(ZonedDateTime.now(ZoneOffset.UTC).format(formatter))
                        .timeZone("UTC")
                        .build();

        ApiErrorResponse appointmentCheckIn = new ActionRequester(
                requestSpecification,
                AppointmentEndpoint.CHANGE_STATUS,
                ResponseSpecs.internalServerError()
        )
                .execute(appointmentMissed.getUuid(), checkInRequest)
                .extract()
                .as(ApiErrorResponse.class);

        ErrorDetails error = appointmentCheckIn.getError();

        assertNotNull(
                error,
                "Тело ошибки не содержит поле 'error'"
        );

        assertAll(
                () -> assertEquals(
                        ApiErrorMessage.APPOINTMENT_STATUS_CAN_NOT_BE_CHANGED_FROM_MISSED_TO_CHECKEDIN,
                        error.getMessage(),
                        "Текст сообщения об ошибке не совпадает"
                ),
                () -> assertEquals(
                        "org.openmrs.module.appointments.helper.AppointmentServiceHelper:107",
                        error.getCode(),
                        "Код ошибки не совпадает"
                ),
                () -> assertNotNull(
                        error.getDetail(),
                        "В ответе отсутствует detail со stack trace"
                )
        );

        String stopDateTime = visitResponse.getStopDatetime();
        softly.assertThat(stopDateTime).isEqualTo(null);
        // очистка
        new VisitSteps(requestSpecification).deleteVisit(visitResponse.getUuid(), "Clean");
    }

    @Test
    @DisplayName("D-5.2. Дефект: создание визита по Missed-встрече должно возвращать ошибку")
    @Tag("negative")
    @Tag("critical")
    @PatientSession
    @Disabled("Known bug: API returns 201 instead of 400/409")
    public void createVisitForMissedAppointmentShouldBeRejected() {
        PatientResponse patient = SessionStorage.getPatient();

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

        ZonedDateTime appointmentStart = ZonedDateTime.now(ZoneOffset.UTC);

        String startDateTime = appointmentStart.format(formatter);
        String endDateTime = appointmentStart.plusMinutes(1).format(formatter);

        // Предусловие: создаём встречу.
        CreateAppointmentRequest createAppointmentRequest =
                CreateAppointmentRequest.builder()
                        .patientUuid(patient.getUuid())
                        .serviceUuid(entities.getFirstAppointmentServiceUuid())
                        .locationUuid(entities.getFirstLocationUuid())
                        .startDateTime(startDateTime)
                        .endDateTime(endDateTime)
                        .appointmentKind("Scheduled")
                        .comments("D-5. Проверка запрета создания визита по Missed-встрече")
                        .dateAppointmentScheduled(startDateTime)
                        .build();

        AppointmentResponse appointmentResponse =
                entities.createAppointment(createAppointmentRequest);

        assertNotNull(
                appointmentResponse.getUuid(),
                "В ответе на создание встречи отсутствует uuid"
        );

        // Предусловие: переводим встречу в Missed.
        AppointmentResponse appointmentMissed =
                entities.changeStatusMissed(appointmentResponse.getUuid());

        softly.assertThat(appointmentMissed.getStatus())
                .as("Встреча не была переведена в статус Missed")
                .isEqualTo(AppointmentConstants.STATUS_MISSED);

        // Действие: пытаемся создать визит по Missed-встрече.
        CreateVisitRequest visitRequest = CreateVisitRequest.builder()
                .patient(patient.getUuid())
                .visitType(visitTypeUuid)
                .startDatetime(startDateTime)
                .location(appointmentMissed.getLocation().getUuid())
                .build();

        /*
         * Ожидаемое поведение по требованию:
         * сервер должен отклонить создание визита и вернуть ошибку.
         *
         * Текущее фактическое поведение:
         * сервер возвращает 201 и создаёт активный визит.
         */
        ApiErrorResponse visitErrorResponse = new CrudRequester(
                requestSpecification,
                VisitEndpoint.CREATE,
                ResponseSpecs.internalServerError()
        )
                .create(visitRequest)
                .extract()
                .as(ApiErrorResponse.class);

        ErrorDetails error = visitErrorResponse.getError();

        assertNotNull(
                error,
                "Тело ошибки не содержит поле 'error'"
        );

        assertAll(
                () -> assertEquals(
                        ApiErrorMessage.APPOINTMENT_STATUS_CAN_NOT_BE_CHANGED_FROM_MISSED_TO_CHECKEDIN,
                        error.getMessage(),
                        "Текст сообщения об ошибке не совпадает"
                ),
                () -> assertEquals(
                        "org.openmrs.module.appointments.helper.AppointmentServiceHelper:107",
                        error.getCode(),
                        "Код ошибки не совпадает"
                ),
                () -> assertNotNull(
                        error.getDetail(),
                        "В ответе отсутствует detail со stack trace"
                )
        );
        new VisitSteps(requestSpecification).deleteVisit(visitResponse.getUuid(), "Clean");
    }


    private EncounterResponse getVisitNoteResponse(CreateEncounterRequest visitNoteRequest){

        EncounterResponse visitNoteResponse = new CrudRequester(
                requestSpecification,
                EncounterEndpoint.CREATE,
                ResponseSpecs.created())
                .create(visitNoteRequest)
                .extract().as(EncounterResponse.class);

        return visitNoteResponse;
    }

    private CreateEncounterRequest getVisitNoteRequest(){
        CreateEncounterRequest visitNoteRequest = CreateEncounterRequest.builder()
                .patient(patientResponse.getUuid())
                .visit(visitResponse.getUuid())
                .encounterType(entities.encounterTypeUuid(EncounterType.VISIT_NOTE))
                .encounterDatetime(entities.formatDateTime(ZonedDateTime.now(ZoneOffset.UTC))).location(locationUuid)
                .obs(List.of())
                .build();

        return visitNoteRequest;

    }



}
