package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$x;

@Getter
public class PatientChartPageLocators {

    private final SelenideElement appointmentsLink = $$("a, button").findBy(exactText("Appointments"));
    private final SelenideElement visitsLink = $$("a, button").findBy(exactText("Visits"));
    private final SelenideElement actionsButton = $$("button").findBy(exactText("Actions"));
    private final SelenideElement endActiveVisitMenuItem =
            $$("[role='menuitem']").findBy(exactText("End active visit"));
    private final SelenideElement confirmEndVisitButton =
            $$("[role='dialog'] button").findBy(exactText("End Visit"));
    private final SelenideElement activeVisitBadge =
            $$("button").findBy(exactText("Active Visit"));
    private final SelenideElement addVisitButton = $$("button").findBy(exactText("Add visit"));
    private final SelenideElement visitNoteButton = $("button[aria-label='Visit note']");
    private final SelenideElement openMrsId = $x(
            "//span[contains(@class, 'cds--tag__label')]/span[normalize-space(.)='OpenMRS ID:']/following-sibling::span[1]"
    );
}
