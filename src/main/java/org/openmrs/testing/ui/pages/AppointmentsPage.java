package org.openmrs.testing.ui.pages;

import lombok.Getter;
import org.openmrs.testing.ui.locators.pages.AppointmentsPageLocators;
import org.openmrs.testing.ui.pages.components.AppointmentForm;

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
        locators.getAddAppointmentButton().shouldBe(visible).click();
        return new AppointmentForm(patientUuid).shouldBeOpened();
    }
}
