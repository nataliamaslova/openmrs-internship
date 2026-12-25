package org.openmrs.testing.api;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EncounterType {
    ADMISSION("Admission"),
    ADULT_VISIT("Adult Visit"),
    ATTACHMENT_UPLOAD("Attachment Upload"),
    BED_ASSIGNMENT("Bed Assignment"),
    CANCEL_ADT("Cancel ADT"),
    CHECK_IN("Check In"),
    CHECK_OUT("Check Out"),
    CONSULTATION("Consultation"),
    DISCHARGE("Discharge"),
    IMMUNIZATIONS("Immunizations"),
    INPATIENT_NOTE("Inpatient Note"),
    INTRA_HOSPITAL_TRANSFER("Intra-Hospital Transfer"),
    LAB_RESULTS("Lab Results"),
    MENTAL_HEALTH_ASSESSMENT("Mental Health Assessment"),
    ORDER("Order"),
    TRANSFER("Transfer"),
    TRANSFER_REQUEST("Transfer Request"),
    VISIT_NOTE("Visit Note"),
    VITALS("Vitals");

    private final String display;
}
