package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;
import org.openqa.selenium.By;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class AppointmentsDashboardPageLocators {
    private final SelenideElement appointmentList = $("[data-testid='appointment-list']");
    private final SelenideElement datePickerButton = $("[data-testid='appointment-date-picker'] button[aria-label='Calendar']");
    private final ElementsCollection calendarDays = $$("[role='dialog'] [role='grid'] [role='button'][aria-label]");
    private final SelenideElement statusFilterButton = $("#statusMultiSelect button[role='combobox']");
    private final ElementsCollection statusOptions = $$("#statusMultiSelect [role='option']");
    private final ElementsCollection appointmentRows = $$("[data-testid='appointment-list'] tbody tr").filterBy(visible);
    private final By appointmentCells = By.cssSelector("td");
    private final SelenideElement appointmentTimeHeader = $("[data-testid='appointment-list'] th[id$='header-dateTime']");
    private final SelenideElement appointmentTimeSortButton = appointmentTimeHeader.$("button");
    private final SelenideElement patientNameSortButton = $$("th button").findBy(exactText("Patient name"));
}
