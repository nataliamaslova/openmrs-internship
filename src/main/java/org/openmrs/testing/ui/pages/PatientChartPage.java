package org.openmrs.testing.ui.pages;

import lombok.Getter;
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
        locators.getAppointmentsLink().shouldBe(visible).click();
        return new AppointmentsPage(patientUuid).shouldBeOpened();    }

    public PatientChartPage openVisits() {
        locators.getVisitsLink().shouldBe(visible).click();
        return this;
    }

    public StartVisitPanel openStartVisit() {
        locators.getActionsButton().shouldBe(visible).click();
        locators.getAddVisitButton().shouldBe(visible).click();
        return new StartVisitPanel().shouldBeOpened();
    }

    public PatientChartPage endActiveVisit() {
        locators.getActionsButton().shouldBe(visible).click();
        locators.getEndActiveVisitMenuItem().shouldBe(visible).click();
        locators.getConfirmEndVisitButton().shouldBe(visible).click();
        locators.getActiveVisitBadge().should(disappear);
        return this;
    }

    public VisitNotePanel openVisitNote() {
        locators.getVisitNoteButton().shouldBe(visible).click();
        return new VisitNotePanel().shouldBeOpened();
    }
}
