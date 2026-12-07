package org.openmrs.testing.ui.pages.components;

import lombok.Getter;
import org.openmrs.testing.ui.locators.components.VisitNotePanelLocators;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class VisitNotePanel {

    private final VisitNotePanelLocators locators =
            new VisitNotePanelLocators();

    public VisitNotePanel shouldBeOpened() {
        locators.getPanelTitle().shouldBe(visible);
        return this;
    }

    public VisitNotePanel addDiagnosis(String diagnosis) {
        locators.getDiagnosisSearch().shouldBe(visible).setValue(diagnosis);

        $$("[role='option']")
                .findBy(exactText(diagnosis))
                .shouldBe(visible)
                .click();

        return this;
    }

    public VisitNotePanel enterNotes(String notes) {
        locators.getNotesInput().shouldBe(visible).setValue(notes);
        return this;
    }

    public void save() {
        locators.getSaveButton().shouldBe(visible).click();
    }
}
