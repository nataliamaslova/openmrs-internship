package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.Condition;
import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.pages.HomePageLocators;

@Getter
public class HomePage extends BasePage<HomePage> {

    private final HomePageLocators locators = new HomePageLocators();

    public HomePage shouldBeOpened() {
        locators.getLocationTitle().shouldBe(Condition.visible);
        return this;
    }

    @Override
    public String url() {
        return "/home/service-queues";
    }

    public AppointmentsDashboardPage openAppointments() {
        return StepLogger.log("Open the appointments dashboard", () -> {
            locators.getAppointmentsLink().shouldBe(Condition.visible).click();
            return new AppointmentsDashboardPage();
        });
    }
}
