package org.openmrs.testing.ui.pages;

import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.pages.PatientChartPageLocators;
import org.openmrs.testing.ui.pages.components.StartVisitPanel;
import org.openmrs.testing.ui.pages.components.VisitNotePanel;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.visible;

@Getter
public class PatientChartPage extends BasePage<PatientChartPage> {

    private final String patientUuid;
    private final PatientChartPageLocators locators = new PatientChartPageLocators();


    public PatientChartPage(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    @Override
    public String url() {
        return "/patient/" + patientUuid + "/chart/patient-summary";
    }

    public PatientChartPage shouldBeOpened() {
        locators.getActionsButton().shouldBe(visible);
        return this;
    }

    public PatientChartPage shouldDisplayOpenMrsId(String expectedOpenMrsId) {
        locators.getOpenMrsId().shouldBe(visible).shouldHave(exactText(expectedOpenMrsId));
        return this;
    }

    public AppointmentsPage openAppointments() {
        return StepLogger.log("Open appointments for patient: " + patientUuid, () -> {
            locators.getAppointmentsLink().shouldBe(visible).click();
            return new AppointmentsPage(patientUuid).shouldBeOpened();
        });
    }

    public PatientChartPage openVisits() {
        return StepLogger.log("Open visits for patient: " + patientUuid, () -> {
            locators.getVisitsLink().shouldBe(visible).click();
            return this;
        });
    }

    public StartVisitPanel openStartVisit() {
        return StepLogger.log("Open the start visit panel", () -> {
            locators.getActionsButton().shouldBe(visible).click();
            locators.getAddVisitButton().shouldBe(visible).click();
            return new StartVisitPanel().shouldBeOpened();
        });
    }

    public PatientChartPage endActiveVisit() {
        return StepLogger.log("End the active visit for patient: " + patientUuid, () -> {
            locators.getActionsButton().shouldBe(visible).click();
            locators.getEndActiveVisitMenuItem().shouldBe(visible).click();
            locators.getConfirmEndVisitButton().shouldBe(visible).click();
            locators.getActiveVisitBadge().should(disappear);
            return this;
        });
    }

    public VisitNotePanel openVisitNote() {
        return StepLogger.log("Open the visit note panel", () -> {
            locators.getVisitNoteButton().shouldBe(visible).click();
            return new VisitNotePanel().shouldBeOpened();
        });
    }
}
