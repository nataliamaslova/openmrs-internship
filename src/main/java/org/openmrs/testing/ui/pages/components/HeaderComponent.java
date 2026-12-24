package org.openmrs.testing.ui.pages.components;

import com.codeborne.selenide.Selenide;
import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.components.HeaderComponentLocators;
import org.openmrs.testing.ui.pages.LoginPage;
import org.openmrs.testing.ui.pages.PatientRegistrationPage;

import static com.codeborne.selenide.Condition.visible;

@Getter
public class HeaderComponent {

    private final HeaderComponentLocators locators =
            new HeaderComponentLocators();

    public PatientRegistrationPage openPatientRegistration() {
        return StepLogger.log("Open patient registration", () -> {
            locators.getAddPatientButton().click();
            return Selenide.page(PatientRegistrationPage.class);
        });
    }

    public PatientSearchPanel openPatientSearch() {
        return StepLogger.log("Open patient search", () -> {
            locators.getSearchPatientButton().click();
            return new PatientSearchPanel();
        });
    }

    public LoginPage logout() {
        return StepLogger.log("Log out through the UI", () -> {
            locators.getMyAccountButton()
                    .shouldBe(visible)
                    .click();

            locators.getLogoutButton()
                    .shouldBe(visible)
                    .click();

            return new LoginPage().shouldBeOpened();
        });
    }
}
