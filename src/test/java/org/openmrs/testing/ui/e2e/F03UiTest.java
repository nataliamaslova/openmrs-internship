package org.openmrs.testing.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.pages.AppointmentsPage;
import org.openmrs.testing.ui.pages.PatientRegistrationPage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byText;
import static com.codeborne.selenide.Selenide.$;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class F03UiTest extends BaseUiTest {

    private static final String APPOINTMENT_LOCATION =
            Config.getProperty("patient.locationName");

    private final TestDataFactory factory =
            new TestDataFactory(getRequestSpecification());
    private final PatientSteps patientSteps =
            new PatientSteps(getRequestSpecification());
    private final AppointmentSteps appointmentSteps =
            new AppointmentSteps(getRequestSpecification());
    private final AppointmentServiceSteps appointmentServiceSteps =
            new AppointmentServiceSteps(getRequestSpecification());
    private final VisitSteps visitSteps =
            new VisitSteps(getRequestSpecification());

    private String createdPatientUuid;

    @Test
    @DisplayName("F-3. Путь «пациент не явился»: регистрация → встреча → " +
            "Missed → визит не создаётся, пациент доступен для повторной записи")
    @Tag("positive")
    @Tag("hight")
    public void patientDidNotShow() {
        loginAsAdminAtOutpatientClinic();

        PatientRequest request = factory.validPatientRequest();
        String givenName = request.getPerson()
                .getNames().get(0).getGivenName();
        String familyName = request.getPerson()
                .getNames().get(0).getFamilyName();
        LocalDate birthDate = LocalDate.parse(
                request.getPerson().getBirthdate().substring(0, 10)
        );

        // Регистрация пациента через UI.
        new PatientRegistrationPage()
                .open()
                .shouldBeOpened()
                .enterName(givenName, null, familyName)
                .selectGender(request.getPerson().getGender())
                .enterBirthDate(birthDate);

        $(byText("Register patient"))
                .shouldBe(enabled)
                .click();
        $(byText("New Patient Created")).shouldBe(visible);

        // API: пациент создан, и он один — имя генерируется уникальным.
        List<String> patientUuids = patientSteps.findPatientUuids(givenName);
        assertEquals(
                1,
                patientUuids.size(),
                "Пациент с уникальным именем не найден через API"
        );

        createdPatientUuid = patientUuids.getFirst();
        registerPatientForCleanup(createdPatientUuid);

        // Проверяем, что UI сохранил на бэкенде те же данные.
        PatientResponse patient = patientSteps.getPatient(createdPatientUuid);

        assertEquals(
                familyName,
                patient.getPerson().getPreferredName().getFamilyName()
        );
        assertEquals(
                request.getPerson().getGender(),
                patient.getPerson().getGender()
        );
        assertTrue(
                patient.getPerson().getBirthdate()
                        .startsWith(birthDate.toString()),
                "Дата рождения в БД не совпадает с введённой в UI"
        );

        // Название существующей услуги получаем через API,
        // а не хардкодим в тесте.
        String serviceName = appointmentServiceSteps
                .getFirstExistingService()
                .getName();

        LocalDateTime appointmentStart = RandomData.randomFutureDateTime()
                .withSecond(0)
                .withNano(0);

        AppointmentsPage appointmentsPage =
                new AppointmentsPage(createdPatientUuid)
                        .open()
                        .shouldBeOpened();

        createAppointment(
                appointmentsPage,
                appointmentStart,
                serviceName,
                "F-3 auto test"
        );

        // UUID встречи, созданной через UI, получаем через API.
        List<AppointmentResponse> createdAppointments =
                appointmentSteps.findAllByPatient(createdPatientUuid);

        assertEquals(
                1,
                createdAppointments.size(),
                "После создания первой встречи у пациента должна быть одна встреча"
        );

        // Регистрируем встречу до смены статуса: при падении следующего
        // шага общий cleanup всё равно отменит созданную встречу.
        registerAppointmentForCleanup(
                createdAppointments.getFirst().getUuid()
        );

        // Переводим встречу в Missed через форму редактирования.
        appointmentsPage
                .editAppointment()
                .selectAppointmentStatus(AppointmentConstants.STATUS_MISSED)
                .saveEditedAppointment();

        List<AppointmentResponse> missedAppointments =
                appointmentSteps.findAllByPatient(createdPatientUuid);

        assertEquals(1, missedAppointments.size());
        assertEquals(
                AppointmentConstants.STATUS_MISSED,
                missedAppointments.getFirst().getStatus()
        );

        // Проверяем всю историю визитов, включая неактивные.
        assertTrue(
                visitSteps.getPatientVisits(createdPatientUuid).isEmpty(),
                "У пациента со статусом Missed не должно быть визитов"
        );

        // Missed не должен блокировать повторную запись.
        // Вторую встречу ставим на следующие сутки, чтобы исключить
        // пересечение с первой по времени.
        createAppointment(
                appointmentsPage,
                appointmentStart.plusDays(1),
                serviceName,
                "F-3 rebooking"
        );

        List<AppointmentResponse> appointmentsAfterRebooking =
                appointmentSteps.findAllByPatient(createdPatientUuid);

        // Регистрируем обе встречи. Повторная регистрация первой
        // безопасна благодаря дедупликации в TestEntityManager.
        appointmentsAfterRebooking.stream()
                .map(AppointmentResponse::getUuid)
                .forEach(this::registerAppointmentForCleanup);

        List<String> statuses = appointmentsAfterRebooking.stream()
                .map(AppointmentResponse::getStatus)
                .toList();

        assertEquals(2, statuses.size());
        assertTrue(
                statuses.containsAll(List.of(
                        AppointmentConstants.STATUS_MISSED,
                        AppointmentConstants.STATUS_SCHEDULED
                )),
                "Ожидались встречи Missed и Scheduled, фактически: " + statuses
        );
    }

    private void createAppointment(
            AppointmentsPage page,
            LocalDateTime start,
            String serviceName,
            String notes
    ) {
        page.addAppointment()
                .selectLocation(APPOINTMENT_LOCATION)
                .selectService(serviceName)
                .selectAppointmentType(AppointmentConstants.KIND_SCHEDULED)
                .setDateTime(start)
                .setDurationMinutes(
                        AppointmentConstants.DEFAULT_DURATION_MINUTES
                )
                .enterNotes(notes)
                .save()
                .shouldHaveAppointment();
    }
}
