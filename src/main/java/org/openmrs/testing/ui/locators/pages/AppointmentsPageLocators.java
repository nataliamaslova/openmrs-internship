package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class AppointmentsPageLocators {

    private final SelenideElement addAppointmentButton = $$("button").findBy(exactText("Add"));
}