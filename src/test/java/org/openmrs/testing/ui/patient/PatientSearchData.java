package org.openmrs.testing.ui.patient;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PreferredName;
import org.openmrs.testing.api.requests.steps.PatientSteps;

record PatientSearchData(String fullName, String openMrsId) {

    static PatientSearchData load(RequestSpecification requestSpecification, String patientUuid) {
        PatientResponse patient = new PatientSteps(requestSpecification).getPatient(patientUuid);
        PreferredName name = patient.getPerson().getPreferredName();
        String fullName = name.getGivenName() + " " + name.getFamilyName();
        String openMrsId = patient.getIdentifiers().getFirst().getIdentifier();

        return new PatientSearchData(fullName, openMrsId);
    }
}
