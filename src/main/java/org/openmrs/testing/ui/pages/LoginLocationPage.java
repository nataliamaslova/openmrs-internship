package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.Condition;
import lombok.Getter;
import org.openmrs.testing.ui.locators.pages.LoginLocationPageLocators;

@Getter
public class LoginLocationPage extends BasePage<LoginLocationPage> {

    private final LoginLocationPageLocators locators = new LoginLocationPageLocators();

    public void shouldDisplayWelcomeMessage(String username) {
        locators.getWelcomeMessage().shouldHave(Condition.text(username));
    }

    public HomePage selectOutpatientClinic() {
        locators.getOutpatientClinic()
                .shouldBe(Condition.visible)
                .click();

        locators.getConfirmLocationButton()
                .shouldBe(Condition.visible)
                .click();

        return new HomePage().shouldBeOpened();
    }

    @Override
    public String url() {
        return "/login/location";
    }
}
