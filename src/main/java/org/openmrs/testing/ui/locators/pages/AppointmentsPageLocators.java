package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.$;

@Getter
public class AppointmentsPageLocators {

    private final SelenideElement addAppointmentButton = $$("button").findBy(exactText("Add"));
    private final SelenideElement appointmentOptionsButton =
            $("div[class*='patient-appointments-action-menu'] button:has(svg[aria-label='Options'])");

    private final SelenideElement editAppointmentMenuItem = $("#editAppointment");

    private final SelenideElement noUpcomingAppointmentsMessage = $$("[data-extension-id='appointments-details-widget'] p")
            .findBy(exactText("There are no upcoming appointments to display for this patient"));

    private final ElementsCollection appointmentRows =
            $$("[data-extension-id='appointments-details-widget'] tr");

}
