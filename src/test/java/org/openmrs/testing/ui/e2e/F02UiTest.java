package org.openmrs.testing.ui.e2e;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.AppointmentServiceResponse;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.HomePage;
import org.openmrs.testing.ui.pages.PatientChartPage;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

@Epic("E2E")
@Feature("Appointment cancellation and patient availability for rebooking")
@Tag("ui")
class F02UiTest extends BaseUiTest {
    private static final String APPOINTMENT_LOCATION =
            Config.getProperty("patient.locationName");
    private static final int APPOINTMENT_DAYS_AHEAD = 2;

    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("F-02 UI E2E | Cancelling an appointment and keeping the patient available for rebooking")
    void cancelsAppointmentAndKeepsPatientAvailableForRebooking() {
        PersonRequest expectedPerson = new TestDataFactory(getRequestSpecification())
                .validPersonWithPhone();

        HomePage homePage = loginAsAdminAtOutpatientClinic();

        homePage.header()
                .openPatientRegistration()
                .fillPatientForm(expectedPerson)
                .registerPatient();


        PatientSteps patientSteps = new PatientSteps(getRequestSpecification());
        String patientLookupName = expectedPerson.getNames().getFirst().getGivenName()
                + " " + expectedPerson.getNames().getFirst().getFamilyName();

        List<String> patientUuids = patientSteps.findPatientUuids(patientLookupName);

        assertThat(patientUuids).hasSize(1);

        String patientUuid = patientUuids.getFirst();
        PatientResponse savedPatient = patientSteps.getPatient(patientUuid);

        assertThatModels(expectedPerson, savedPatient.getPerson()).match();
        registerPatientForCleanup(patientUuid);
        assertThat(savedPatient.isVoided()).isFalse();

        String patientDisplayName = savedPatient.getPerson().getPreferredName().getDisplay();
        String openMrsId = savedPatient.getIdentifiers().getFirst().getIdentifier();

        PatientChartPage patientChartPage = homePage
                .open()
                .shouldBeOpened()
                .header()
                .openPatientSearch()
                .search(patientDisplayName)
                .openPatient(patientDisplayName, patientUuid)
                .shouldDisplayOpenMrsId(openMrsId);

        AppointmentServiceResponse service = new AppointmentServiceSteps(getRequestSpecification())
                .getFirstExistingService();

        LocalDateTime appointmentStart = new TestEntityManager(getRequestSpecification())
                .createDateTime(APPOINTMENT_DAYS_AHEAD, ZoneId.systemDefault())
                .toLocalDateTime();

        patientChartPage
                .openAppointments()
                .addAppointment()
                .fillAppointmentDetails(
                        APPOINTMENT_LOCATION,
                        service.getName(),
                        appointmentStart,
                        AppointmentConstants.DEFAULT_DURATION_MINUTES
                )
                .save()
                .shouldBeOpened()
                .shouldHaveAppointment();

        AppointmentSteps appointmentSteps = new AppointmentSteps(getRequestSpecification());
        AppointmentResponse firstAppointment = appointmentSteps.findByPatientServiceAndStartTime(
                patientUuid, service.getUuid(), appointmentStart
        );

        registerAppointmentForCleanup(firstAppointment.getUuid());

        assertThat(firstAppointment.getStatus()).isEqualTo(AppointmentConstants.STATUS_SCHEDULED);

        patientChartPage
                .openAppointments()
                .editAppointment()
                .openEditAppointmentForm()
                .selectAppointmentStatus(AppointmentConstants.STATUS_CANCELLED)
                .saveEditedAppointment()
                .shouldBeOpened()
                .shouldHaveNoUpcomingAppointments();

        AppointmentResponse cancelledAppointment = appointmentSteps.getAppointment(firstAppointment.getUuid());
        assertThat(cancelledAppointment.getStatus()).isEqualTo(AppointmentConstants.STATUS_CANCELLED);

        homePage
                .open()
                .shouldBeOpened()
                .openAppointments()
                .shouldBeOpened()
                .selectAppointmentDate(appointmentStart.toLocalDate())
                .shouldShowCorrectAppointmentStatus(
                        openMrsId,
                        AppointmentConstants.STATUS_CANCELLED
                );


        homePage
                .open()
                .shouldBeOpened()
                .header()
                .openPatientSearch()
                .search(patientDisplayName)
                .openPatient(patientDisplayName, patientUuid)
                .openAppointments()
                .addAppointment()
                .shouldBeOpened();

        assertThat(patientSteps.getPatient(patientUuid).isVoided()).isFalse();
    }
}
