package org.openmrs.testing.api;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterObservationRequest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.storage.ConceptRegistry;
import org.openmrs.testing.storage.EncounterTypeRegistry;
import org.openmrs.testing.storage.SessionStorage;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static io.restassured.RestAssured.given;

public class TestEntityManager {

	private final TestDataFactory testDataFactory;
	private final PatientSteps patientSteps;
	private final AppointmentSteps appointmentSteps;
	private final VisitSteps visitSteps;
	private RequestSpecification requestSpecification;
	private final EncounterTypeRegistry encounterTypeRegistry;
	private final EncounterSteps encounterSteps;
	private final ConceptRegistry conceptRegistry;


	private final List<String> createdPatientUuids = new ArrayList<>();
	private final List<String> createdAppointmentUuids = new ArrayList<>();
	private final List<String> createdVisitUuids = new ArrayList<>();

	protected static final DateTimeFormatter OPENMRS_DATE_TIME =
			DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

	public TestEntityManager(RequestSpecification requestSpecification) {
		this.testDataFactory = new TestDataFactory(requestSpecification);
		this.patientSteps = new PatientSteps(requestSpecification);
		this.appointmentSteps = new AppointmentSteps(requestSpecification);
		this.visitSteps = new VisitSteps(requestSpecification);
		this.requestSpecification = requestSpecification;
		this.encounterSteps = new EncounterSteps(requestSpecification);                          // ←
		this.encounterTypeRegistry = new EncounterTypeRegistry(this.encounterSteps);
		this.conceptRegistry = new ConceptRegistry(this.encounterSteps);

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

		createdPatientUuids.add(patient.getUuid());
		return patient;
	}

	// Форматирование даты
	public  String formatDateTime(ZonedDateTime dateTime) {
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


	/**
	 * Метод без аргументов для использования в AppointmentSessionExtension
	 * Пользователь уже создан через аннотацию @PatientSession
	 * @return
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
	public ZonedDateTime createDateTime(){
		ZonedDateTime date = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(1)
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);
		return date;
	}


	public VisitResponse createVisit(CreateVisitRequest createVisitRequest){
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

	public VisitResponse createVisit(){
		PatientResponse patient = SessionStorage.getPatient();
		AppointmentResponse appointmentResponse = SessionStorage.getAppointment();
		// CreateVisitRequest.builder()
		//				.visitType(visitTypeUuid)
		//				.patient(patientResponse.getUuid())
		//				.startDatetime(startDatetime)
		//				.location(locationUuid)
		//				.build();
		// locationUuid = appointment.getLocation().getUuid();
		// visitTypeUuid = entities.getFirstVisitTypeUuid();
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

	public EncounterResponse createEncounterVitals(Double value, String concept){
		PatientResponse patient = SessionStorage.getPatient();
		AppointmentResponse appointment = SessionStorage.getAppointment();
		VisitResponse visit = SessionStorage.getVisit();

		String 	dateNow = ZonedDateTime.now(ZoneOffset.UTC)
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

	/** Типобезопасный доступ к UUID encounter-типа по enum. */
	public String encounterTypeUuid(EncounterType type) {
		return encounterTypeRegistry.getUuid(type);
	}

	/**
	 * Получение UUID concept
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
		createdVisitUuids.forEach(this::safeDeleteVisit);
		createdAppointmentUuids.forEach(this::safeCancelAppointment);
		createdPatientUuids.forEach(this::safeDeletePatient);

		createdVisitUuids.clear();
		createdAppointmentUuids.clear();
		createdPatientUuids.clear();
	}

	private void safeCancelAppointment(String uuid) {
		try {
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
					"Failed to close visit " + uuid + ": " + e.getMessage()
			);
		}
	}

}
