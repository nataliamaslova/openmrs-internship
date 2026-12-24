package org.openmrs.testing.ui.pages.components;

import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.components.StartVisitPanelLocators;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class StartVisitPanel {

    private final StartVisitPanelLocators locators = new StartVisitPanelLocators();

    public StartVisitPanel shouldBeOpened() {
        locators.getPanelTitle().shouldBe(visible);
        return this;
    }

    public StartVisitPanel selectAppointment() {
        locators.getAppointmentRows()
                .shouldHave(size(1))
                .first()
                .$("label")
                .shouldBe(visible)
                .click();
        return this;
    }

    public StartVisitPanel selectLocation(String location) {
        locators.getLocationCombobox().shouldBe(visible).click();
        $$("[role='option']")
                .findBy(exactText(location))
                .shouldBe(visible)
                .click();
        return this;
    }

    public StartVisitPanel selectVisitType(String visitType) {
        locators.getVisitTypeLabels()
                .findBy(exactText(visitType))
                .shouldBe(visible)
                .click();
        return this;
    }

    public void startVisit() {
        StepLogger.log("Start the visit", () -> {
            locators.getStartVisitButton().shouldBe(visible).click();
        });
    }
}
