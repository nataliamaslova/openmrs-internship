package org.openmrs.testing.ui.locators.components;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class AppointmentFormLocators {
    public static final String DATE_SEGMENT_VALUE_ATTRIBUTE = "aria-valuenow";
    private static final String PATIENT_DOUBLE_BOOKING_MESSAGE =
            "Patient already booked for an appointment at this time";

    private final SelenideElement locationSelect = $("#location");
    private final SelenideElement serviceSelect = $("#service");
    private final SelenideElement appointmentTypeSelect = $("#appointmentType");
    private final SelenideElement providerSelect = $("#provider");

    private final SelenideElement dayInput = $$("#datePickerInput [role='spinbutton']").get(0);
    private final SelenideElement monthInput = $$("#datePickerInput [role='spinbutton']").get(1);
    private final SelenideElement yearInput = $$("#datePickerInput [role='spinbutton']").get(2);

    private final SelenideElement timeInput = $("#time-picker");
    private final SelenideElement timePeriodSelect = $("select[aria-label='Time']");
    private final SelenideElement durationInput = $("#duration");
    private final SelenideElement notesInput = $("#appointmentNote");

    private final SelenideElement formTitle =
            $("#omrs-workspaces-container")
                    .$$("*")
                    .findBy(exactText("Create new appointment"));

    private final SelenideElement patientDoubleBookingNotification =
            $$("[role='alertdialog'] .cds--actionable-notification__title")
                    .findBy(exactText(PATIENT_DOUBLE_BOOKING_MESSAGE));

    private final SelenideElement saveButton = $$("button").findBy(exactText("Save and close"));

    private final SelenideElement editFormTitle = $("#omrs-workspaces-container")
            .$$("*").findBy(exactText("Edit appointment"));

    private final SelenideElement appointmentStatusSelect = $("#appointmentStatus");
}
