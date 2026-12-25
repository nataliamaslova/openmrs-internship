package org.openmrs.testing.ui.pages.components;

import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.components.VisitNotePanelLocators;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.visible;

@Getter
public class VisitNotePanel {

    private final VisitNotePanelLocators locators =
            new VisitNotePanelLocators();

    public VisitNotePanel shouldBeOpened() {
        locators.getPanelTitle().shouldBe(visible);
        return this;
    }

    public VisitNotePanel addDiagnosis(String diagnosis) {
        return StepLogger.log("Add diagnosis: " + diagnosis, () -> {
            locators.getDiagnosisSearch().shouldBe(visible).setValue(diagnosis);

            locators.getDiagnosisResults()
                    .findBy(exactText(diagnosis))
                    .shouldBe(visible)
                    .click();

            return this;
        });
    }

    public VisitNotePanel markDiagnosisAsPrimary(String diagnosis) {
        return StepLogger.log("Mark diagnosis as primary: " + diagnosis, () -> {
            locators.primaryCheckboxLabelForDiagnosis(diagnosis).shouldBe(visible).click();
            return this;
        });
    }

    public VisitNotePanel enterNotes(String notes) {
        locators.getNotesInput().shouldBe(visible).setValue(notes);
        return this;
    }

    public void save() {
        StepLogger.log("Save the visit note", () -> {
            locators.getSaveButton().shouldBe(visible).click();
            locators.getPanelTitle().should(disappear);
        });
    }
}
