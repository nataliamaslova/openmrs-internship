package org.openmrs.testing.api;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.apache.http.HttpStatus;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterObservationRequest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.UserSteps;
import org.openmrs.testing.api.requests.steps.UserSteps.TestUser;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.storage.ConceptRegistry;
import org.openmrs.testing.storage.EncounterTypeRegistry;
import org.openmrs.testing.storage.SessionStorage;


import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import static io.restassured.RestAssured.given;


public class TestEntityManager {

    private final TestDataFactory testDataFactory;
    private final PatientSteps patientSteps;
    private final AppointmentSteps appointmentSteps;
    private final VisitSteps visitSteps;
    private final EncounterTypeRegistry encounterTypeRegistry;
    private final EncounterSteps encounterSteps;
    private final ConceptRegistry conceptRegistry;
    private final UserSteps userSteps;
    private final RequestSpecification requestSpecification;


    private final List<String> createdPatientUuids = new ArrayList<>();
    private final List<String> createdAppointmentUuids = new ArrayList<>();
    private final List<String> createdVisitUuids = new ArrayList<>();
    private final List<String> diagnosesToVoidUuids = new ArrayList<>();
    private final List<String> encountersToVoidUuids = new ArrayList<>();
    private final List<String> visitsToCloseUuids = new ArrayList<>();
    private final List<TestUser> createdUsers = new ArrayList<>();

    protected static final DateTimeFormatter OPENMRS_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
    private ZonedDateTime dateNow = ZonedDateTime.now(ZoneOffset.UTC)
            .minusMinutes(1);


    public TestEntityManager(RequestSpecification requestSpecification) {
        this.testDataFactory = new TestDataFactory(requestSpecification);
        this.patientSteps = new PatientSteps(requestSpecification);
        this.appointmentSteps = new AppointmentSteps(requestSpecification);
        this.visitSteps = new VisitSteps(requestSpecification);
        this.requestSpecification = requestSpecification;
        this.encounterSteps = new EncounterSteps(requestSpecification);                          // ←
        this.encounterTypeRegistry = new EncounterTypeRegistry(this.encounterSteps);
        this.conceptRegistry = new ConceptRegistry(this.encounterSteps);

        this.userSteps = new UserSteps(requestSpecification);
    }

    /**
     * Создаёт пациента по готовому запросу (ожидается 201) и запоминает его для удаления
     */
    public PatientResponse createPatient(PatientRequest request) {
        PatientResponse patient = patientSteps.createPatient(request);

        if (patient == null || patient.getUuid() == null) {
            throw new IllegalStateException(
                    "Сервер не вернул UUID созданного пациента"
            );
        }

        registerPatientForCleanup(patient.getUuid());
        return patient;
    }

    /**
     * Попытка создать пациента без проверки статуса: для негативных тестов, ответ проверяет тест.
     * Если сервер всё же создал пациента (201), он будет удалён в cleanup()
     */
    public Response attemptCreatePatient(PatientRequest request) {
        Response response = patientSteps
                .createPatient(request, ResponseSpecs.anyStatus())
                .extract().response();

        if (response.statusCode() == HttpStatus.SC_CREATED) {
            registerPatientForCleanup(createdPatientUuid(response, request));
        }

        return response;
    }

    /**
     * UUID пациента, которого сервер создал, хотя тест ждал отказа: без него пациент не будет удалён.
     * Берётся из ответа; если его там нет, ищется по идентификатору из запроса,
     * а без идентификатора — по имени и фамилии. Найденный пациент принимается
     * только при единственном совпадении, чтобы не удалить чужую запись.
     * Если однозначно найти не удалось — явная ошибка сразу, а не в cleanup():
     * там её перекрыл бы softly.assertAll() из finally в BaseApiTest
     */
    private String createdPatientUuid(Response response, PatientRequest request) {
        String fromBody = uuidFromBody(response);
        if (fromBody != null) {
            return fromBody;
        }

        String query = patientSearchQuery(request);
        List<String> found = List.of();
        String searchProblem = null;
        if (query != null) {
            try {
                found = patientSteps.findPatientUuids(query);
            } catch (RuntimeException | AssertionError e) {
                searchProblem = e.getMessage();
            }
        }
        if (found.size() == 1) {
            return found.getFirst();
        }

        throw new IllegalStateException(
                "Сервер ответил 201 Created, но UUID созданного пациента не удалось определить: в ответе нет uuid, "
                        + (query == null ? "в запросе нет ни идентификатора, ни имени для поиска"
                        : searchProblem != null ? "поиск по '" + query + "' не выполнен: " + searchProblem
                        : "поиск по '" + query + "' вернул совпадений: " + found.size())
                        + ". Пациент мог остаться на стенде и не будет удалён автоматически"
        );
    }

    /**
     * uuid из тела ответа; null, если его нет или тело не JSON
     */
    private static String uuidFromBody(Response response) {
        try {
            String uuid = response.jsonPath().getString("uuid");
            return uuid == null || uuid.isBlank() ? null : uuid;
        } catch (RuntimeException notJson) {
            return null;
        }
    }

    /**
     * Что искать: первый непустой идентификатор, иначе "имя фамилия"; null, если искать не по чему
     */
    private static String patientSearchQuery(PatientRequest request) {
        if (request.getIdentifiers() != null) {
            for (IdentifierRequest identifier : request.getIdentifiers()) {
                if (identifier != null && identifier.getIdentifier() != null && !identifier.getIdentifier().isBlank()) {
                    return identifier.getIdentifier();
                }
            }
        }
        if (request.getPerson() != null && request.getPerson().getNames() != null) {
            for (NameRequest name : request.getPerson().getNames()) {
                if (name == null) {
                    continue;
                }
                String fullName = (Objects.toString(name.getGivenName(), "") + " "
                        + Objects.toString(name.getFamilyName(), "")).trim();
                if (!fullName.isEmpty()) {
                    return fullName;
                }
            }
        }
        return null;
    }

    public void registerPatientForCleanup(String patientUuid) {
        if (patientUuid == null || patientUuid.isBlank()) {
            throw new IllegalArgumentException("Patient UUID must not be blank");
        }

        if (!createdPatientUuids.contains(patientUuid)) {
            createdPatientUuids.add(patientUuid);
        }
    }

    // ===============================
    // ПАЦИЕНТ
    // ===============================

    public PatientResponse createPatient() {
        PatientResponse patient = testDataFactory.createPatient();

        if (patient == null || patient.getUuid() == null) {
            throw new IllegalStateException(
                    "Сервер не вернул UUID созданного пациента"
            );
        }

        registerPatientForCleanup(patient.getUuid());
        return patient;
    }

    /**
     * Пользователь без ролей для тестов входа; удаляется в cleanup() полностью (purge)
     */
    public TestUser createUser() {
        TestUser user = userSteps.createUser(TestDataFactory.validUserRequest());

        if (user.user() == null || user.uuid() == null) {
            throw new IllegalStateException(
                    "Сервер не вернул UUID созданного пользователя"
            );
        }

        createdUsers.add(user);
        return user;
    }

    // Форматирование даты
    public String formatDateTime(ZonedDateTime dateTime) {
        return OPENMRS_DATE_TIME.format(dateTime);
    }

    public String plusMinutes(String dateTime, long minutes) {
        ZonedDateTime parsed = ZonedDateTime.parse(dateTime, OPENMRS_DATE_TIME);
        return formatDateTime(parsed.plusMinutes(minutes));
    }

    // ===============================
    // ВСТРЕЧА
    // ===============================

    //Подготовка тела к созданию CreateAppointment
    public CreateAppointmentRequest buildAppointmentRequest(
            String patientUuid,
            String serviceUuid,
            String locationUuid,
            ZonedDateTime start,
            String comments
    ) {
        return CreateAppointmentRequest.builder()
                .patientUuid(patientUuid)
                .serviceUuid(serviceUuid)
                .locationUuid(locationUuid)
                .providers(List.of())
                .dateAppointmentScheduled(formatDateTime(ZonedDateTime.now(ZoneOffset.UTC)))

                .appointmentKind("Scheduled")
                .comments(comments)
                .startDateTime(formatDateTime(start))
                .endDateTime(formatDateTime(start.plusMinutes(30)))
                .build();
    }

    public AppointmentResponse createAppointment(
            CreateAppointmentRequest request
    ) {
        AppointmentResponse appointment =
                appointmentSteps.createAppointment(request);

        if (appointment == null || appointment.getUuid() == null) {
            throw new IllegalStateException(
                    "Сервер не вернул UUID созданной встречи"
            );
        }

        createdAppointmentUuids.add(appointment.getUuid());
        return appointment;
    }

    public void registerAppointmentForCleanup(String appointmentUuid) {
        if (appointmentUuid == null || appointmentUuid.isBlank()) {
            throw new IllegalArgumentException(
                    "Appointment UUID must not be blank"
            );
        }

        if (!createdAppointmentUuids.contains(appointmentUuid)) {
            createdAppointmentUuids.add(appointmentUuid);
        }
    }

    /** Registers an externally created visit to be closed during cleanup. */
    public void registerVisitForClosure(String visitUuid) {
        if (visitUuid == null || visitUuid.isBlank()) {
            throw new IllegalArgumentException("Visit UUID must not be blank");
        }

        if (!visitsToCloseUuids.contains(visitUuid)) {
            visitsToCloseUuids.add(visitUuid);
        }
    }

    /** Registers an externally created encounter to be voided during cleanup. */
    public void registerEncounterForCleanup(String encounterUuid) {
        if (encounterUuid == null || encounterUuid.isBlank()) {
            throw new IllegalArgumentException("Encounter UUID must not be blank");
        }

        if (!encountersToVoidUuids.contains(encounterUuid)) {
            encountersToVoidUuids.add(encounterUuid);
        }
    }

    /** Registers an externally created diagnosis to be voided during cleanup. */
    public void registerDiagnosisForCleanup(String diagnosisUuid) {
        if (diagnosisUuid == null || diagnosisUuid.isBlank()) {
            throw new IllegalArgumentException("Diagnosis UUID must not be blank");
        }

        if (!diagnosesToVoidUuids.contains(diagnosisUuid)) {
            diagnosesToVoidUuids.add(diagnosisUuid);
        }
    }


    /**
     * Метод без аргументов для использования в AppointmentSessionExtension
     * Пользователь уже создан через аннотацию @PatientSession
     */
    public AppointmentResponse createAppointment() {
        PatientResponse patient = SessionStorage.getPatient();

        CreateAppointmentRequest request = buildAppointmentRequest(
                patient.getUuid(),
                getFirstAppointmentServiceUuid(),
                getFirstLocationUuid(),
                createDateTime(),
                "Created by AppointmentSession"
        );

        return createAppointment(request);
    }

    // Метод для извлечения ServiceUuid
    public String getFirstAppointmentServiceUuid() {
        List<String> serviceUuids = given()
                .spec(requestSpecification)
                .when()
                .get(ReferenceEndpoint.APPOINTMENT_SERVICES.getUrl())
                .then()
                .spec(ResponseSpecs.ok())
                .extract()
                .jsonPath()
                .getList("uuid", String.class);

        if (serviceUuids == null || serviceUuids.isEmpty()) {
            throw new IllegalStateException(
                    "На стенде не найдена ни одна услуга"
            );
        }

        return serviceUuids.get(0);
    }

    // Метод для извлечения LocationUuid
    public String getFirstLocationUuid() {
        List<String> locationUuids = given()
                .spec(requestSpecification)
                .when()
                .get(ReferenceEndpoint.LOCATIONS.getUrl())
                .then()
                .spec(ResponseSpecs.ok())
                .extract()
                .jsonPath()
                .getList("results.uuid", String.class);

        if (locationUuids == null || locationUuids.isEmpty()) {
            throw new IllegalStateException(
                    "На стенде не найдена ни одна локация"
            );
        }

        return locationUuids.get(0);
    }

    //  Сменя статус созданной встречи на MISSED
    public AppointmentResponse changeStatusMissed(String appointmentUUID){
        return new AppointmentSteps(requestSpecification).changeStatusOnMissed(appointmentUUID, formatDateTime(dateNow));
    }

    //  Сменя статус созданной встречи на SCHEDULED
    public AppointmentResponse changeStatusScheduled(String appointmentUUID){
        return new AppointmentSteps(requestSpecification).changeStatusOnScheduled(appointmentUUID, formatDateTime(dateNow));
    }

    //  Сменя статус созданной встречи на CheckIn
    public AppointmentResponse changeStatusCheckIn(String appointmentUUID){
        return new AppointmentSteps(requestSpecification).changeStatusOnCheckIn(appointmentUUID, formatDateTime(dateNow));
    }


    // ===============================
    // ВИЗИТ
    // ===============================

    // Метод для извлечения visitTypeUuid
    public String getFirstVisitTypeUuid() {
        List<String> visitTypeUuids = given()
                .spec(requestSpecification)
                .when()
                .get(ReferenceEndpoint.VISIT_TYPES.getUrl())
                .then()
                .spec(ResponseSpecs.ok())
                .extract()
                .jsonPath()
                .getList("results.uuid", String.class);

        if (visitTypeUuids == null || visitTypeUuids.isEmpty()) {
            throw new IllegalStateException(
                    "Сервер не вернул ни одного типа визита"
            );
        }
        return visitTypeUuids.get(0);
    }

    // Метод подготовки дат для встречи
    public ZonedDateTime createDateTime() {
        return ZonedDateTime.now(ZoneOffset.UTC)
                .plusDays(1)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);
    }

    // Создаёт дату встречи через указанное число дней в заданном часовом поясе.
    public ZonedDateTime createDateTime(int daysAhead, ZoneId zone) {
        return ZonedDateTime.now(zone)
                .plusDays(daysAhead)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);
    }


    public VisitResponse createVisit(CreateVisitRequest createVisitRequest) {
        VisitResponse visitResponse =
                visitSteps.createVisit(createVisitRequest);

        if (visitResponse == null || visitResponse.getUuid() == null) {
            throw new IllegalStateException(
                    "Сервер не вернул UUID созданного визита"
            );
        }

        createdVisitUuids.add(visitResponse.getUuid());
        return visitResponse;
    }

    public VisitResponse createVisit() {
        PatientResponse patient = SessionStorage.getPatient();
        AppointmentResponse appointmentResponse = SessionStorage.getAppointment();
        String dateNow = ZonedDateTime.now(ZoneOffset.UTC)
                .minusMinutes(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"));
        CreateVisitRequest visitRequest = CreateVisitRequest.builder()
                .patient(patient.getUuid())
                .visitType(getFirstVisitTypeUuid())
                .location(appointmentResponse.getLocation().getUuid())
                .startDatetime(dateNow)
                .build();

        VisitResponse visitResponse =
                visitSteps.createVisit(visitRequest);

        if (visitResponse == null || visitResponse.getUuid() == null) {
            throw new IllegalStateException(
                    "Сервер не вернул UUID созданного визита"
            );
        }

        createdVisitUuids.add(visitResponse.getUuid());
        return visitResponse;
    }


    // ===============================
    // ЭНКАУНТЕРЫ
    // ===============================

    /**
     * Создание энкаунтрера
     */

    public EncounterResponse createEncounterVitals(Double value, String concept) {
        PatientResponse patient = SessionStorage.getPatient();
        AppointmentResponse appointment = SessionStorage.getAppointment();
        VisitResponse visit = SessionStorage.getVisit();

        String dateNow = ZonedDateTime.now(ZoneOffset.UTC)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"));

        List<EncounterObservationRequest> list = new ArrayList<>();
        EncounterObservationRequest observationRequest = EncounterObservationRequest.builder()
                .value(value)
                .concept(concept)
                .build();

        list.add(observationRequest);

        CreateEncounterRequest vitals = CreateEncounterRequest.builder()
                .patient(patient.getUuid())
                .visit(visit.getUuid())
                .encounterType(encounterTypeUuid(EncounterType.VITALS))
                .encounterDatetime(dateNow)
                .location(appointment.getLocation().getUuid())
                .obs(list)
                .build();

        EncounterResponse encounterVitals = new EncounterSteps(requestSpecification).createEncounter(vitals);
        return encounterVitals;

    }

    /**
     * Типобезопасный доступ к UUID encounter-типа по enum.
     */
    public String encounterTypeUuid(EncounterType type) {
        return encounterTypeRegistry.getUuid(type);
    }

    /**
     * Получение UUID concept
     *
     * @param concept
     * @return UUID concept
     */
    public String conceptUuid(Concept concept) {
        return conceptRegistry.getUuid(concept);
    }


    // ===============================
    // УДАЛЕНИЕ
    // ===============================

    public void removePatientFromCleanup(String patientUuid) {
        createdPatientUuids.remove(patientUuid);
    }

    public void cleanup() {
        diagnosesToVoidUuids.forEach(this::safeDeleteDiagnosis);
        encountersToVoidUuids.forEach(this::safeDeleteEncounter);
        visitsToCloseUuids.forEach(this::safeCloseVisit);
        createdVisitUuids.forEach(this::safeDeleteVisit);
        createdAppointmentUuids.forEach(this::safeCancelAppointment);
        createdPatientUuids.forEach(this::safeDeletePatient);
        createdUsers.forEach(this::safeDeleteUser);

        createdVisitUuids.clear();
        diagnosesToVoidUuids.clear();
        encountersToVoidUuids.clear();
        visitsToCloseUuids.clear();
        createdAppointmentUuids.clear();
        createdPatientUuids.clear();
        createdUsers.clear();
    }

    private void safeCancelAppointment(String uuid) {
        try {
            String status = appointmentSteps.getAppointment(uuid).getStatus();
            if (AppointmentConstants.STATUS_CANCELLED.equals(status)) {
                return;
            }
            if (AppointmentConstants.STATUS_MISSED.equals(status)) {
                appointmentSteps.changeAppointmentStatus(uuid, AppointmentConstants.STATUS_SCHEDULED);
            } else if (AppointmentConstants.STATUS_COMPLETED.equals(status)) {
                appointmentSteps.undoLastStatusChange(uuid);
            }
            appointmentSteps.cancelAppointment(uuid);
        } catch (Throwable e) {
            System.err.println(
                    "Failed to cancel appointment " + uuid + ": " + e.getMessage()
            );
        }
    }

    private void safeDeletePatient(String uuid) {
        try {
            patientSteps.deletePatient(uuid, "Cleanup");
        } catch (Throwable e) {
            System.err.println(
                    "Failed to delete patient " + uuid + ": " + e.getMessage()
            );
        }
    }

    private void safeDeleteVisit(String uuid) {
        try {
            visitSteps.deleteVisit(uuid, "Cleanup");
        } catch (Throwable e) {
            System.err.println(
                    "Failed to delete visit " + uuid + ": " + e.getMessage()
            );
        }
    }

    private void safeDeleteEncounter(String uuid) {
        try {
            encounterSteps.deleteEncounter(uuid, "F-01 test cleanup");
        } catch (Throwable e) {
            System.err.println(
                    "Failed to void encounter " + uuid + ": " + e.getMessage()
            );
        }
    }

    private void safeDeleteDiagnosis(String uuid) {
        try {
            encounterSteps.deleteDiagnosis(uuid, "F-01 test cleanup");
        } catch (Throwable e) {
            System.err.println(
                    "Failed to void diagnosis " + uuid + ": " + e.getMessage()
            );
        }
    }

    private void safeDeleteUser(TestUser user) {
        try {
            userSteps.delete(user);
        } catch (Exception e) {
            System.err.println(
                    "Failed to delete user " + user.uuid() + ": " + e.getMessage()
            );
        }
    }

    private void safeCloseVisit(String uuid) {
        try {
            VisitResponse visit = visitSteps.getVisit(uuid);
            if (visit.getStopDatetime() == null || visit.getStopDatetime().isBlank()) {
                visitSteps.closeVisit(
                        uuid,
                        OffsetDateTime.now(ZoneOffset.UTC).format(OPENMRS_DATE_TIME)
                );
            }
        } catch (Throwable e) {
            System.err.println(
                    "Failed to close visit " + uuid + ": " + e.getMessage()
            );
        }
    }

    // Подготавливает запрос запланированной встречи с данными, найденными на стенде
    public CreateAppointmentRequest prepareScheduledAppointmentRequest(
            String patientUuid,
            String comments
    ) {
        String serviceUuid = getFirstAppointmentServiceUuid();
        String locationUuid = getFirstLocationUuid();
        String providerUuid =
                new EncounterSteps(requestSpecification).getAnyActiveProviderUuid();

        return appointmentSteps.prepareScheduledAppointment(
                patientUuid,
                serviceUuid,
                locationUuid,
                providerUuid,
                comments
        );
    }

    // Создаёт встречи с переданными статусами: первая в 08:00 UTC,
    // каждая следующая на час позже. Делегирует создание перегрузке со списком времени.
    public List<AppointmentResponse> createAppointmentsWithStatuses(
            List<PatientResponse> patients,
            List<String> statuses,
            String comments
    ) {
        List<LocalTime> times = IntStream.range(0, patients.size())
                .mapToObj(i -> LocalTime.of(8, 0).plusHours(i))
                .toList();

        return createAppointmentsWithStatuses(patients, statuses, times, comments);
    }

    // Создаёт встречи через три дня с заданными статусами и временем начала.
    // Пациент, статус и время сопоставляются по индексу; встречи регистрируются для очистки.
    public List<AppointmentResponse> createAppointmentsWithStatuses(
            List<PatientResponse> patients,
            List<String> statuses,
            List<LocalTime> times,
            String comments
    ) {
        List<AppointmentResponse> appointments = new ArrayList<>();
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(3);

        for (int i = 0; i < patients.size(); i++) {
            CreateAppointmentRequest request = prepareScheduledAppointmentRequest(patients.get(i).getUuid(), comments);
            OffsetDateTime start = date.atTime(times.get(i)).atOffset(ZoneOffset.UTC);

            request.setStartDateTime(start.toString());
            request.setEndDateTime(start.plusMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES).toString());
            request.setStatus(statuses.get(i));

            AppointmentResponse appointment = createAppointment(request);
            SessionStorage.add(appointment);
            appointments.add(appointment);
        }

        return appointments;
    }
}
