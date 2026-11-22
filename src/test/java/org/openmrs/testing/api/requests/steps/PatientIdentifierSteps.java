package org.openmrs.testing.api.requests.steps;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;

public final class PatientIdentifierSteps {
    private PatientIdentifierSteps() {
    }

    public static IdentifierRequest preparePatientIdentifier(RequestSpecification requestSpec) {
        return new PatientSteps(requestSpec).preparePatientIdentifier();
    }
}
