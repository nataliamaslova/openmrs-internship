package org.openmrs.testing.ui.pages.components;

import com.codeborne.selenide.Selenide;
import lombok.Getter;
import org.openmrs.testing.ui.locators.components.HeaderComponentLocators;
import org.openmrs.testing.ui.pages.PatientRegistrationPage;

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
}