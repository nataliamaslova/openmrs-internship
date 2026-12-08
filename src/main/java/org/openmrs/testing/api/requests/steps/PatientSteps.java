package org.openmrs.testing.api.requests.steps;

import io.restassured.common.mapper.TypeRef;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.constants.TestErrorMessages;
import org.openmrs.testing.api.models.ResultsResponse;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.identifier_response.GeneratedIdentifierResponse;
import org.openmrs.testing.api.models.identifier_response.IdentifierSourceResponse;
import org.openmrs.testing.api.models.patient_request.*;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonAttributeResponse;
import org.openmrs.testing.api.models.patient_response.PersonResponse;
import org.openmrs.testing.api.models.reference_response.LocationResponse;
import org.openmrs.testing.api.requests.skeleton.enums.IdentifierEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.PatientEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.PersonEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.ReferenceRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.PersonAttributeTypeRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.api.constants.TestErrorMessages;
import org.openmrs.testing.config.Config;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class PatientSteps {
    private final RequestSpecification requestSpecification;

    public PatientSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    public IdentifierRequest preparePatientIdentifier() {
        IdentifierSourceResponse source = findIdentifierSource();
        LocationResponse location = findLocation();

        GeneratedIdentifierResponse generated = new ActionRequester(
                requestSpecification, IdentifierEndpoint.GENERATE, ResponseSpecs.created())
                .execute(source.getUuid(), null)
                .extract().as(GeneratedIdentifierResponse.class);

        if (generated == null || !hasText(generated.getIdentifier())) {
            throw new IllegalStateException("The identifier source returned an empty patient identifier");
        }

        return IdentifierRequest.builder()
                .identifier(generated.getIdentifier())
                .identifierType(source.getIdentifierType().getUuid())
                .location(location.getUuid())
                .preferred(true)
                .build();
    }

    public PatientRequest prepareNewPatient() {
        return PatientRequest.builder()
                .identifiers(List.of(preparePatientIdentifier()))
                .person(PersonRequest.builder()
                        .gender("F")
                        .birthdate("1990-01-01")
                        .birthdateEstimated(false)
                        .dead(false)
                        .names(List.of(NameRequest.builder()
                                .givenName("ApiTest")
                                .familyName(uniqueFamilyName())
                                .build()))
                        .addresses(List.of(Address.builder()
                                .address1("32, Test Lane")
                                .cityVillage("Vancouver")
                                .country("Canada")
                                .postalCode("V6B 1A1")
                                .build()))
                        .build())
                .build();
    }

    public PatientResponse createPatient(PatientRequest patient) {
        return new CrudRequester(requestSpecification, PatientEndpoint.CREATE, ResponseSpecs.created())
                .create(patient).extract().as(PatientResponse.class);
    }

    // Used by patient validation tests that expect an error response
    public ValidatableResponse createPatient(
            PatientRequest patient,
            ResponseSpecification expectedResponse
    ) {
        return new CrudRequester(
                requestSpecification,
                PatientEndpoint.CREATE,
                expectedResponse
        ).create(patient);
    }

    public ApiErrorResponse createPatientExpectingBadRequest(PatientRequest patient) {
        return createPatient(patient, ResponseSpecs.badRequest())
                .extract()
                .as(ApiErrorResponse.class);
    }

    public PatientResponse getPatient(String patientUuid) {
        return new CrudRequester(requestSpecification, PatientEndpoint.GET_BY_UUID, ResponseSpecs.ok())
                .get(patientUuid, Map.of("v", "full")).extract().as(PatientResponse.class);
    }

    public PatientResponse updatePatient(String patientUuid, PersonUpdateRequest update) {
        PatientResponse patient = getPatient(patientUuid);
        if (patient.getPerson() == null || !hasText(patient.getPerson().getUuid())) {
            throw new IllegalStateException("Patient response does not contain a person UUID");
        }
        new CrudRequester(requestSpecification, PersonEndpoint.UPDATE, ResponseSpecs.ok())
                .update(patient.getPerson().getUuid(), update);
        return getPatient(patientUuid);
    }

    public void updatePatientName(String personUuid, String nameUuid, NameRequest update) {
        new ActionRequester(requestSpecification, PersonEndpoint.UPDATE_NAME, ResponseSpecs.ok())
                .execute(Map.of("uuid", personUuid, "nameUuid", nameUuid), update);
    }

    public void updatePatientAddress(String personUuid, String addressUuid, Address update) {
        new ActionRequester(requestSpecification, PersonEndpoint.UPDATE_ADDRESS, ResponseSpecs.ok())
                .execute(Map.of("uuid", personUuid, "addressUuid", addressUuid), update);
    }

    public void updatePatientAttribute(String personUuid, String attributeUuid, PersonAttributeRequest update) {
        new ActionRequester(requestSpecification, PersonEndpoint.UPDATE_ATTRIBUTE, ResponseSpecs.ok())
                .execute(Map.of("uuid", personUuid, "attributeUuid", attributeUuid), update);
    }

    /**
     * Finds the existing name, address, and email records for the patient.
     * Updates those records and reloads the patient so the test can verify the saved values.
     */
    public PatientResponse updatePatientDetails(
            String patientUuid,
            NameRequest updatedName,
            Address updatedAddress,
            PersonAttributeRequest updatedEmail
    ) {
        //загружает карточку и берёт из неё данные человека
        PersonResponse person = getPatient(patientUuid).getPerson();
        //возвращает UUID человека, который нужен для запросов редактирования.
        String personUuid = person.getUuid();

        // Find the patient's existing email attribute by its type UUID.
        PersonAttributeResponse email = person.getAttributes().stream()
                .filter(attribute -> updatedEmail.getAttributeType().equals(attribute.getAttributeType().getUuid()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Registered patient's email was not found"));
        //update full name(given, middle,last)
        updatePatientName(personUuid, person.getPreferredName().getUuid(), updatedName);
        updatePatientAddress(personUuid, person.getPreferredAddress().getUuid(), updatedAddress);
        updatePatientAttribute(personUuid, email.getUuid(), updatedEmail);

        return getPatient(patientUuid);
    }

    /**
     * Archives a synthetic patient; it does not permanently purge the record.
     */
    public void deletePatient(String patientUuid, String reason) {
        new CrudRequester(requestSpecification, PatientEndpoint.DELETE, ResponseSpecs.noContent())
                .delete(patientUuid, Map.of("reason", reason));
    }

    public List<String> findPatientUuids(String query) {
        ResultsResponse<PatientResponse> response = new SearchRequester(
                requestSpecification, PatientEndpoint.SEARCH, ResponseSpecs.ok())
                .search(Map.of("q", query))
                .extract().as(new TypeRef<ResultsResponse<PatientResponse>>() {
                });
        return results(response, "patient search").stream().map(PatientResponse::getUuid).toList();
    }

    /**
     * UUID типа атрибута человека по отображаемому имени, например "Telephone Number"
     */
    public String findPersonAttributeTypeUuid(String displayName) {
        return new PersonAttributeTypeRequester(
                requestSpecification, ReferenceEndpoint.GET_PERSON_ATTRIBUTE_TYPES, ResponseSpecs.ok())
                .getAll().getResults().stream()
                .filter(type -> displayName.equals(type.getDisplay()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        TestErrorMessages.PERSON_ATTRIBUTE_TYPE_NOT_FOUND.formatted(displayName)))
                .getUuid();
    }

    private IdentifierSourceResponse findIdentifierSource() {
        String sourceName = Config.getProperty("patient.identifierSourceName");
        String typeName = Config.getProperty("patient.identifierTypeName");
        ResultsResponse<IdentifierSourceResponse> response = new ReferenceRequester(
                requestSpecification, IdentifierEndpoint.GET_SOURCES, ResponseSpecs.ok())
                .read(Map.of("v", "full"))
                .extract().as(new TypeRef<ResultsResponse<IdentifierSourceResponse>>() {
                });

        return results(response, "identifier sources").stream()
                .filter(source -> sourceName.equals(source.getName()))
                .filter(source -> source.getIdentifierType() != null
                        && typeName.equals(source.getIdentifierType().getName()))
                .filter(source -> hasText(source.getUuid()) && hasText(source.getIdentifierType().getUuid()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Identifier source '" + sourceName + "' for type '" + typeName + "' was not found"));
    }

    private LocationResponse findLocation() {
        String name = Config.getProperty("patient.locationName");
        ResultsResponse<LocationResponse> response = new ReferenceRequester(
                requestSpecification, ReferenceEndpoint.LOCATIONS, ResponseSpecs.ok())
                .read(Map.of("q", name, "v", "default"))
                .extract().as(new TypeRef<ResultsResponse<LocationResponse>>() {
                });

        return results(response, "locations").stream()
                .filter(location -> name.equals(location.getName()) && hasText(location.getUuid()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Location '" + name + "' was not found"));
    }

    private static <T> List<T> results(ResultsResponse<T> response, String resource) {
        if (response == null || response.getResults() == null) {
            throw new IllegalStateException("Response for " + resource + " does not contain results");
        }
        return response.getResults();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String uniqueFamilyName() {
        String suffix = ThreadLocalRandom.current().ints(12, 'a', 'z' + 1)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        return "Patient" + suffix;
    }

    /**
     * Находит UUID типа атрибута пациента по его отображаемому имени
     * в справочнике OpenMRS, например Email или Telephone Number.
     * Этот UUID передаётся в поле attributeType при сборке запроса пациента.
     */
    public String findAttributeTypeUuid(String attributeTypeName) {
        ResponseSpecification okResponseSpec = ResponseSpecs.ok();
        PersonAttributeTypeRequester requester = new PersonAttributeTypeRequester(
                requestSpecification,
                ReferenceEndpoint.GET_PERSON_ATTRIBUTE_TYPES,
                okResponseSpec
        );
        return requester.getAll().getResults().stream()
                .filter(type -> attributeTypeName.equals(type.getDisplay()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        TestErrorMessages.PERSON_ATTRIBUTE_TYPE_NOT_FOUND.formatted(attributeTypeName)
                ))
                .getUuid();
    }

    /**
     * Формирует значение параметра q для поиска пациента.
     * Берёт из запроса на регистрацию полное имя или OpenMRS ID
     * в зависимости от выбранного критерия поиска.
     */
    public String buildSearchQuery(String searchBy, PatientRequest patient) {
        if ("name".equals(searchBy)) {
            NameRequest name = patient.getPerson().getNames().getFirst();
            return name.getGivenName() + " " + name.getFamilyName();
        }

        return patient.getIdentifiers().getFirst().getIdentifier();
    }
}
