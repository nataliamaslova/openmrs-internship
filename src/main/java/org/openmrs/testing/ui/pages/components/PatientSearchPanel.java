package org.openmrs.testing.ui.pages.components;

import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.components.PatientSearchPanelLocators;
import org.openmrs.testing.ui.pages.PatientChartPage;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

@Getter
public class PatientSearchPanel {

    private final PatientSearchPanelLocators locators =
            new PatientSearchPanelLocators();

    public PatientSearchPanel search(String nameOrIdentifier) {
        return StepLogger.log("Search for patient: " + nameOrIdentifier, () -> {
            locators.getSearchInput().shouldBe(visible).setValue(nameOrIdentifier);
            locators.getSearchButton().shouldBe(visible).click();
            return this;
        });
    }

    public PatientChartPage openPatient(String patientName, String patientUuid) {
        return StepLogger.log("Open patient chart: " + patientUuid, () -> {
            locators.getPatientResultLinks()
                    .findBy(text(patientName))
                    .shouldBe(visible)
                    .click();

            return new PatientChartPage(patientUuid).shouldBeOpened();
        });
    }
}
