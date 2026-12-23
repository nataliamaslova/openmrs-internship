package org.openmrs.testing.ui.pages.components;

import com.codeborne.selenide.Selenide;
import lombok.Getter;
import org.openmrs.testing.ui.locators.components.HeaderComponentLocators;
import org.openmrs.testing.ui.pages.LoginPage;
import org.openmrs.testing.ui.pages.PatientRegistrationPage;

import static com.codeborne.selenide.Condition.visible;

@Getter
public class HeaderComponent {

    private final HeaderComponentLocators locators =
            new HeaderComponentLocators();

    public PatientRegistrationPage openPatientRegistration() {
        locators.getAddPatientButton().click();
        return Selenide.page(PatientRegistrationPage.class);
    }

    public PatientSearchPanel openPatientSearch() {
        locators.getSearchPatientButton().click();
        return new PatientSearchPanel();
    }

    public LoginPage logout() {
        locators.getMyAccountButton()
                .shouldBe(visible)
                .click();

        locators.getLogoutButton()
                .shouldBe(visible)
                .click();

        return new LoginPage().shouldBeOpened();
    }
}
