package org.openmrs.testing.api.requests.steps;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.patient_request.AddressRequest;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.reference.IdentifierSourceResponse;
import org.openmrs.testing.api.models.reference.ReferenceItemResponse;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.ReferenceRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.config.Config;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class PatientSteps {

    private final RequestSpecification requestSpecification;

    public PatientSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    public PatientRequest prepareNewPatient() {
        IdentifierSourceResponse source = findIdentifierSource();
        ReferenceItemResponse location = findLocation();

        String identifier = new ActionRequester(requestSpecification,
                Endpoint.GENERATE_IDENTIFIER, ResponseSpecs.entityWasCreated())
                .execute(Map.of("sourceUuid", source.getUuid()), Map.of())
                .extract().path("identifier");

        if (identifier == null || identifier.isBlank()) {
            throw new IllegalStateException("The identifier source returned an empty patient identifier");
        }

        return PatientRequest.builder()
                .identifiers(List.of(IdentifierRequest.builder()
                        .identifier(identifier)
                        .identifierType(source.getIdentifierType().getUuid())
                        .location(location.getUuid())
                        .preferred(true)
                        .build()))
                .person(PersonRequest.builder()
                        .gender("F")
                        .birthdate("1990-01-01")
                        .birthdateEstimated(false)
                        .dead(false)
                        .names(List.of(NameRequest.builder()
                                .givenName("ApiTest")
                                .familyName(uniqueFamilyName())
                                .build()))
                        .addresses(List.of(AddressRequest.builder()
                                .address1("32, Test Lane")
                                .cityVillage("Vancouver")
                                .country("Canada")
                                .postalCode("V6B 1A1")
                                .build()))
                        .build())
                .build();
    }

    public PatientResponse createPatient(PatientRequest patient) {
        return new CrudRequester(requestSpecification,
                Endpoint.PATIENT, ResponseSpecs.entityWasCreated())
                .create(patient)
                .extract().as(PatientResponse.class);
    }

    public PatientResponse getPatient(String patientUuid) {
        return new CrudRequester(requestSpecification,
                Endpoint.PATIENT, ResponseSpecs.requestReturnsOK())
                .get(patientUuid, Map.of("v", "full"))
                .extract().as(PatientResponse.class);
    }

    public PatientResponse updatePatient(String patientUuid, PersonUpdateRequest personUpdate) {
        PatientResponse patient = getPatient(patientUuid);

        new CrudRequester(requestSpecification,
                Endpoint.PERSON, ResponseSpecs.requestReturnsOK())
                .update(patient.getPerson().getUuid(), personUpdate);

        return getPatient(patientUuid);
    }

    /** Архивирует карточку пациента через DELETE. */
    public void deletePatient(String patientUuid, String reason) {
        new CrudRequester(requestSpecification,
                Endpoint.PATIENT, ResponseSpecs.requestReturnsNoContent())
                .delete(patientUuid, Map.of("reason", reason));
    }

    public List<String> findPatientUuids(String query) {
        return new SearchRequester(requestSpecification,
                Endpoint.PATIENT, ResponseSpecs.requestReturnsOK())
                .search(Map.of("q", query))
                .extract().jsonPath().getList("results.uuid", String.class);
    }

    private IdentifierSourceResponse findIdentifierSource() {
        String sourceName = Config.getProperty("patient.identifierSourceName");
        String typeName = Config.getProperty("patient.identifierTypeName");

        return new ReferenceRequester(requestSpecification,
                Endpoint.IDENTIFIER_SOURCES, ResponseSpecs.requestReturnsOK())
                .read(Map.of("v", "full"))
                .extract().jsonPath().getList("results", IdentifierSourceResponse.class)
                .stream()
                .filter(source -> sourceName.equals(source.getName()))
                .filter(source -> source.getIdentifierType() != null
                        && typeName.equals(source.getIdentifierType().getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Identifier source '" + sourceName + "' for type '" + typeName + "' was not found"));
    }

    private ReferenceItemResponse findLocation() {
        String locationName = Config.getProperty("patient.locationName");

        return new ReferenceRequester(requestSpecification,
                Endpoint.LOCATIONS, ResponseSpecs.requestReturnsOK())
                .read(Map.of("q", locationName, "v", "default"))
                .extract().jsonPath().getList("results", ReferenceItemResponse.class)
                .stream()
                .filter(location -> locationName.equals(location.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Location '" + locationName + "' was not found"));
    }

    private String uniqueFamilyName() {
        String suffix = ThreadLocalRandom.current().ints(12, 'a', 'z' + 1)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        return "Patient" + suffix;
    }
}
