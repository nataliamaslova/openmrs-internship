package org.openmrs.testing.ui.pages.components;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.components.AppointmentFormLocators;
import org.openmrs.testing.ui.pages.AppointmentsPage;
import org.openqa.selenium.Keys;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;
import static org.openmrs.testing.ui.locators.components.AppointmentFormLocators.DATE_SEGMENT_VALUE_ATTRIBUTE;

@Getter
public class AppointmentForm {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("hh:mm");

    private final String patientUuid;
    private final AppointmentFormLocators locators = new AppointmentFormLocators();

    public AppointmentForm(String patientUuid) {
        this.patientUuid = patientUuid;
    }

    public AppointmentForm shouldBeOpened() {
        locators.getFormTitle().shouldBe(visible);
        return this;
    }

    public AppointmentForm selectLocation(String location) {
        selectOption(locators.getLocationSelect(), location);
        return this;
    }

    public AppointmentForm selectService(String service) {
        selectOption(locators.getServiceSelect(), service);
        return this;
    }

    public AppointmentForm fillAppointmentDetails(
            String location,
            String service,
            LocalDateTime dateTime,
            int durationMinutes
    ) {
        return StepLogger.log("Fill appointment details for patient: " + patientUuid, () -> {
            return selectLocation(location)
                    .selectService(service)
                    .setDateTime(dateTime)
                    .setDurationMinutes(durationMinutes);
        });
    }

    public AppointmentForm selectAppointmentType(String appointmentType) {
        selectOption(locators.getAppointmentTypeSelect(), appointmentType);
        return this;
    }

    public AppointmentForm selectProvider(String provider) {
        selectOption(locators.getProviderSelect(), provider);
        return this;
    }

    public AppointmentForm setDateTime(LocalDateTime dateTime) {
        LocalDate date = dateTime.toLocalDate();

        locators.getDayInput().shouldBe(visible)
                .setValue("%02d".formatted(date.getDayOfMonth()));
        locators.getMonthInput().shouldBe(visible)
                .setValue("%02d".formatted(date.getMonthValue()));
        locators.getYearInput().shouldBe(visible)
                .setValue(String.valueOf(date.getYear()));

        locators.getTimeInput().shouldBe(visible)
                .setValue(dateTime.toLocalTime().format(TIME_FORMAT));

        String period = dateTime.getHour() < 12 ? "AM" : "PM";
        selectOption(locators.getTimePeriodSelect(), period);

        return this;
    }

    public AppointmentForm setDurationMinutes(int minutes) {
        var durationInput = locators.getDurationInput().shouldBe(visible);
        String expectedValue = String.valueOf(minutes);

        durationInput.click();
        durationInput.sendKeys(Keys.chord(Keys.CONTROL, "a"));

        for (int i = 0; i < expectedValue.length(); i++) {
            String expectedPartialValue = expectedValue.substring(0, i + 1);

            durationInput.sendKeys(
                    String.valueOf(expectedValue.charAt(i))
            );
            durationInput.shouldHave(value(expectedPartialValue));
        }

        durationInput.sendKeys(Keys.TAB);
        durationInput.shouldHave(value(expectedValue));

        return this;
    }

    public AppointmentForm enterNotes(String notes) {
        locators.getNotesInput().shouldBe(visible).setValue(notes);
        return this;
    }

    public AppointmentsPage save() {
        return StepLogger.log("Save a new appointment for patient: " + patientUuid, () -> {
            locators.getSaveButton().shouldBe(visible).click();
            locators.getFormTitle().should(disappear);
            return new AppointmentsPage(patientUuid);
        });
    }

    public AppointmentForm clickSave() {
        return StepLogger.log("Submit the appointment form", () -> {
            locators.getSaveButton().shouldBe(visible).click();
            return this;
        });
    }

    public AppointmentForm shouldShowPatientDoubleBookingMessage() {
        locators.getPatientDoubleBookingNotification().shouldBe(visible);
        return this;
    }

    private void selectOption(SelenideElement select, String option) {
        select.shouldBe(visible).selectOption(option);
    }

    public AppointmentForm openEditAppointmentForm() {
        locators.getEditFormTitle().shouldBe(visible);
        return this;
    }

    // Exposes appointment status selection through the form while reusing the shared select helper.
    public AppointmentForm selectAppointmentStatus(String status) {
        return StepLogger.log("Select appointment status: " + status, () -> {
            selectOption(locators.getAppointmentStatusSelect(), status);
            return this;
        });
    }

    public AppointmentsPage saveEditedAppointment() {
        return StepLogger.log("Save appointment changes for patient: " + patientUuid, () -> {
            locators.getSaveButton().shouldBe(visible).click();
            locators.getEditFormTitle().should(disappear);
            return new AppointmentsPage(patientUuid);
        });
    }

    public AppointmentForm shouldHaveLocation(String location) {
        locators.getLocationSelect().getSelectedOption().shouldHave(exactText(location));
        return this;
    }

    public AppointmentForm shouldHaveService(String service) {
        locators.getServiceSelect().getSelectedOption().shouldHave(exactText(service));
        return this;
    }

    public AppointmentForm shouldHaveDateTime(LocalDateTime dateTime) {
        locators.getDayInput().shouldHave(attribute(DATE_SEGMENT_VALUE_ATTRIBUTE, String.valueOf(dateTime.getDayOfMonth())));
        locators.getMonthInput().shouldHave(attribute(DATE_SEGMENT_VALUE_ATTRIBUTE, String.valueOf(dateTime.getMonthValue())));
        locators.getYearInput().shouldHave(attribute(DATE_SEGMENT_VALUE_ATTRIBUTE, String.valueOf(dateTime.getYear())));
        locators.getTimeInput().shouldHave(value(dateTime.toLocalTime().format(TIME_FORMAT)));

        String period = dateTime.getHour() < 12 ? "AM" : "PM";
        locators.getTimePeriodSelect().getSelectedOption().shouldHave(exactText(period));
        return this;
    }

    public AppointmentForm shouldHaveDurationMinutes(int minutes) {
        locators.getDurationInput().shouldHave(value(String.valueOf(minutes)));
        return this;
    }

    public AppointmentForm shouldHaveNotes(String notes) {
        locators.getNotesInput().shouldHave(value(notes));
        return this;
    }
}
