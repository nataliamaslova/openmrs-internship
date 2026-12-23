package org.openmrs.testing.api.patient;

import org.openmrs.testing.api.constants.PersonAttributeTypeNames;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;

enum PatientFormatField {
    PHONE {
        @Override
        PatientRequest prepare(TestDataFactory factory, String value) {
            return factory.patientWithAttribute(PersonAttributeTypeNames.TELEPHONE_NUMBER, value);
        }

        @Override
        String readSavedValue(PatientResponse patient) {
            return readAttributeValue(patient,
                    PersonAttributeTypeNames.TELEPHONE_NUMBER);
        }
    },
    EMAIL {
        @Override
        PatientRequest prepare(TestDataFactory factory, String value) {
            return factory.patientWithAttribute(PersonAttributeTypeNames.EMAIL, value);
        }

        @Override
        String readSavedValue(PatientResponse patient) {
            return readAttributeValue(patient,
                    PersonAttributeTypeNames.EMAIL);
        }
    },
    POSTAL_CODE {
        @Override
        PatientRequest prepare(TestDataFactory factory, String value) {
            return factory.patientWithPostalCode(value);
        }

        @Override
        String readSavedValue(PatientResponse patient) {
            return patient.getPerson()
                    .getPreferredAddress()
                    .getPostalCode();
        }
    };

    abstract PatientRequest prepare(TestDataFactory factory, String value);

    abstract String readSavedValue(PatientResponse patient);

    private static String readAttributeValue(
            PatientResponse patient, String attributeName
    ) {
        return patient.getPerson().getAttributes().stream()
                .filter(attribute -> attributeName.equals(
                        attribute.getAttributeType().getDisplay()))
                .findFirst()
                .orElseThrow()
                .getValue();
    }
}
