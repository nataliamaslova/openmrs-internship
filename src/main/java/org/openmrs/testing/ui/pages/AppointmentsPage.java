package org.openmrs.testing.ui.pages;

import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.pages.AppointmentsPageLocators;
import org.openmrs.testing.ui.pages.components.AppointmentForm;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

@Getter
public class AppointmentsPage extends BasePage<AppointmentsPage> {

    private final String patientUuid;
    private final AppointmentsPageLocators locators =
            new AppointmentsPageLocators();

    public AppointmentsPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/appointments";
    }

    public AppointmentsPage shouldBeOpened() {
        locators.getAddAppointmentButton().shouldBe(visible);
        return this;
    }

    public AppointmentForm addAppointment() {
        return StepLogger.log("Open the appointment creation form for patient: " + patientUuid, () -> {
            locators.getAddAppointmentButton().shouldBe(visible).click();
            return new AppointmentForm(patientUuid).shouldBeOpened();
        });
    }

    public AppointmentsPage shouldHaveAppointment() {
        locators.getAppointmentOptionsButton().shouldBe(visible);
        return this;
    }

    public AppointmentForm editAppointment() {
        return StepLogger.log("Open the appointment editing form for patient: " + patientUuid, () -> {
            locators.getAppointmentOptionsButton().shouldBe(visible).click();
            locators.getEditAppointmentMenuItem().shouldBe(visible).click();
            return new AppointmentForm(patientUuid);
        });
    }

    public AppointmentsPage shouldHaveNoUpcomingAppointments() {
        locators.getNoUpcomingAppointmentsMessage().shouldBe(visible);
        return this;
    }

    public AppointmentsPage shouldDisplayAppointmentStatus(String status) {
        locators.getAppointmentRows().findBy(text(status)).shouldBe(visible);
        return this;
    }
}
