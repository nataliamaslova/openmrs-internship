package org.openmrs.testing.api.patient;

import org.openmrs.testing.api.constants.PersonAttributeTypeNames;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.patient_request.PatientRequest;

enum PatientFormatField {
    PHONE {
        @Override
        PatientRequest prepare(TestDataFactory factory, String value) {
            return factory.patientWithAttribute(PersonAttributeTypeNames.TELEPHONE_NUMBER, value);
        }
    },
    EMAIL {
        @Override
        PatientRequest prepare(TestDataFactory factory, String value) {
            return factory.patientWithAttribute(PersonAttributeTypeNames.EMAIL, value);
        }
    },
    POSTAL_CODE {
        @Override
        PatientRequest prepare(TestDataFactory factory, String value) {
            return factory.patientWithPostalCode(value);
        }
    };

    abstract PatientRequest prepare(TestDataFactory factory, String value);
}