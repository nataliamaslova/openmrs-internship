package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;
import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.pages.PatientRegistrationPageLocators;

import java.time.LocalDate;
import java.util.Locale;

import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.visible;

@Getter
public class PatientRegistrationPage extends BasePage<PatientRegistrationPage> {

    private final PatientRegistrationPageLocators locators =
            new PatientRegistrationPageLocators();

    @Override
    public String url() {
        return "/patient-registration";
    }

    public PatientRegistrationPage shouldBeOpened() {
        locators.getPageTitle().shouldBe(visible);
        return this;
    }

    public PatientRegistrationPage fillPatientForm(PersonRequest person) {
        return StepLogger.log("Fill in the patient registration form", () -> {
            NameRequest name = person.getNames().getFirst();
            Address address = person.getAddresses().getFirst();

            return enterName(name.getGivenName(), name.getMiddleName(), name.getFamilyName())
                    .selectGender(person.getGender())
                    .enterBirthDate(LocalDate.parse(person.getBirthdate()))
                    .enterAddress(
                            address.getAddress1(),
                            address.getCityVillage(),
                            address.getCountry(),
                            address.getPostalCode()
                    )
                    .enterPhone(person.getAttributes().getFirst().getValue());
        });
    }

    public PatientRegistrationPage enterName(
            String givenName,
            String middleName,
            String familyName
    ) {
        locators.getGivenNameInput().shouldBe(visible).setValue(givenName);

        if (middleName != null && !middleName.isBlank()) {
            locators.getMiddleNameInput().shouldBe(visible).setValue(middleName);
        }

        locators.getFamilyNameInput().shouldBe(visible).setValue(familyName);
        return this;
    }

    public PatientRegistrationPage selectGender(String gender) {
        switch (gender) {
            case "M" -> locators.getMaleOption().shouldBe(visible).click();
            case "F" -> locators.getFemaleOption().shouldBe(visible).click();
            default -> throw new IllegalArgumentException(
                    "Unsupported generated patient gender: " + gender
            );
        }

        return this;
    }

    public PatientRegistrationPage enterBirthDate(LocalDate birthDate) {
        SelenideElement day = locators.getBirthDayInput().shouldBe(visible);
        day.click();
        day.sendKeys(String.format(Locale.ROOT, "%02d", birthDate.getDayOfMonth()));

        SelenideElement month = locators.getBirthMonthInput().shouldBe(visible);
        month.click();
        month.sendKeys(String.format(Locale.ROOT, "%02d", birthDate.getMonthValue()));

        SelenideElement year = locators.getBirthYearInput().shouldBe(visible);
        year.click();
        year.sendKeys(String.format(Locale.ROOT, "%04d", birthDate.getYear()));

        return this;
    }

    public PatientRegistrationPage enterAddress(
            String address1,
            String cityVillage,
            String country,
            String postalCode
    ) {
        locators.getAddress1Input().shouldBe(visible).setValue(address1);
        locators.getCityVillageInput().shouldBe(visible).setValue(cityVillage);
        locators.getCountryInput().shouldBe(visible).setValue(country);
        locators.getPostalCodeInput().shouldBe(visible).setValue(postalCode);
        return this;
    }

    public PatientRegistrationPage enterPhone(String phone) {
        locators.getPhoneInput().shouldBe(visible).setValue(phone);
        return this;
    }

    public void registerPatient() {
        StepLogger.log("Register the patient", () -> {
            locators.getRegisterPatientButton().shouldBe(visible).click();
            locators.getRegistrationSuccessMessage().shouldBe(visible);
            locators.getPageTitle().should(disappear);
        });
    }
}
