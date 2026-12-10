package org.openmrs.testing.api.generators;

import lombok.Getter;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonResponse;

@Getter
public enum PatientLengthField {
    GIVEN_NAME(50),
    FAMILY_NAME(50),
    ADDRESS_LINE_1(255),
    CITY_VILLAGE(255),
    COUNTRY(50),
    POSTAL_CODE(50),
    PHONE(50),
    EMAIL(50),
    PATIENT_IDENTIFIER(50);

    private final int maxLength;

    PatientLengthField(int maxLength) {
        this.maxLength = maxLength;
    }

    public String readFromRequest(PatientRequest request) {
        PersonRequest person = request.getPerson();

        return switch (this) {
            case GIVEN_NAME -> person.getNames().getFirst().getGivenName();
            case FAMILY_NAME -> person.getNames().getFirst().getFamilyName();
            case ADDRESS_LINE_1 -> person.getAddresses().getFirst().getAddress1();
            case CITY_VILLAGE -> person.getAddresses().getFirst().getCityVillage();
            case COUNTRY -> person.getAddresses().getFirst().getCountry();
            case POSTAL_CODE -> person.getAddresses().getFirst().getPostalCode();
            case PHONE, EMAIL -> person.getAttributes().getFirst().getValue();
            case PATIENT_IDENTIFIER -> request.getIdentifiers().getFirst().getIdentifier();
        };

    }

    public String readFromResponse(PatientResponse response, PatientRequest request) {
        PersonResponse person = response.getPerson();

        return switch (this) {
            case GIVEN_NAME -> person.getPreferredName().getGivenName();
            case FAMILY_NAME -> person.getPreferredName().getFamilyName();
            case ADDRESS_LINE_1 -> person.getPreferredAddress().getAddress1();
            case CITY_VILLAGE -> person.getPreferredAddress().getCityVillage();
            case COUNTRY -> person.getPreferredAddress().getCountry();
            case POSTAL_CODE -> person.getPreferredAddress().getPostalCode();
            case PHONE, EMAIL -> readSavedAttribute(person, request);
            case PATIENT_IDENTIFIER -> response.getIdentifiers().getFirst().getIdentifier();
        };
    }

    private static String readSavedAttribute(PersonResponse person, PatientRequest request) {
        String attributeTypeUuid = request.getPerson().getAttributes().getFirst().getAttributeType();

        return person.getAttributes().stream()
                .filter(attribute -> attributeTypeUuid.equals(attribute.getAttributeType().getUuid()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Saved attribute not found: " + attributeTypeUuid))
                .getValue();
    }
}
