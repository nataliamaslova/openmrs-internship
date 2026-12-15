package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class HomePageLocators {

    private final SelenideElement locationTitle = $("span[class*='queue-location-header-title__location']");

    private final SelenideElement appointmentsLink = $("[data-extension-id='clinical-appointments-dashboard-link'] a");
}
