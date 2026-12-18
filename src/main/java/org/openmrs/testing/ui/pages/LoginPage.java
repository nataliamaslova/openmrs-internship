package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.Selenide;
import org.openmrs.testing.ui.locators.pages.LoginPageLocators;

import static com.codeborne.selenide.Condition.visible;

public class LoginPage extends BasePage<LoginPage> {

    private final LoginPageLocators locators = new LoginPageLocators();

    @Override
    public String url() {
        return "/login";
    }

    public LoginLocationPage login(String username, String password) {
        locators.getUsernameInput()
                .shouldBe(visible)
                .setValue(username);

        locators.getContinueButton()
                .shouldBe(visible)
                .click();

        locators.getPasswordInput()
                .shouldBe(visible)
                .setValue(password);

        locators.getSubmitButton()
                .shouldBe(visible)
                .click();

        return Selenide.page(LoginLocationPage.class);
    }

    public LoginPage shouldBeOpened() {
        locators.getUsernameInput().shouldBe(visible);
        return this;
    }
}
