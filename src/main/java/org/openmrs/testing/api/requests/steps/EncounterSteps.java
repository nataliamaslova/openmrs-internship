package org.openmrs.testing.api.requests.steps;

import io.restassured.common.mapper.TypeRef;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.ResultsResponse;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_response.DiagnosesResponse;
import org.openmrs.testing.api.models.encounter_response.EncounterReferenceResponse;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.reference_response.ProviderResponse;
import org.openmrs.testing.api.requests.skeleton.enums.EncounterEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.ReferenceRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.util.List;
import java.util.Map;

public class EncounterSteps {

    private final RequestSpecification requestSpecification;

    public EncounterSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    public String getEncounterTypeUuid(String typeName) {
        ResultsResponse<EncounterReferenceResponse> response = new ReferenceRequester(
                requestSpecification,
                ReferenceEndpoint.ENCOUNTER_TYPES,
                ResponseSpecs.ok()
        )
                .read()
                .extract()
                .as(new TypeRef<ResultsResponse<EncounterReferenceResponse>>() {});

        return response.getResults().stream()
                .filter(type -> typeName.equals(type.getDisplay()))
                .map(EncounterReferenceResponse::getUuid)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Encounter type not found: " + typeName
                ));
    }

    public String getEncounterRoleUuid(String roleName) {
        ResultsResponse<EncounterReferenceResponse> response = new ReferenceRequester(
                requestSpecification,
                ReferenceEndpoint.ENCOUNTER_ROLES,
                ResponseSpecs.ok()
        )
                .read()
                .extract()
                .as(new TypeRef<ResultsResponse<EncounterReferenceResponse>>() {});

        return response.getResults().stream()
                .filter(role -> roleName.equals(role.getDisplay()))
                .map(EncounterReferenceResponse::getUuid)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Encounter role not found: " + roleName
                ));
    }

    public String getProviderUuid(String identifier) {
        ResultsResponse<ProviderResponse> response = new ReferenceRequester(
                requestSpecification,
                ReferenceEndpoint.PROVIDERS,
                ResponseSpecs.ok()
        )
                .read(Map.of("q", identifier, "v", "default"))
                .extract()
                .as(new TypeRef<ResultsResponse<ProviderResponse>>() {});

        List<String> matchingUuids = response.getResults().stream()
                .filter(provider -> identifier.equals(provider.getIdentifier()))
                .filter(provider -> !provider.isRetired())
                .map(ProviderResponse::getUuid)
                .toList();

        if (matchingUuids.size() != 1) {
            throw new IllegalStateException(
                    "Expected one active provider with identifier '" + identifier
                            + "', found: " + matchingUuids.size()
            );
        }

        return matchingUuids.getFirst();
    }

    public String getAnyActiveProviderUuid() {
        ResultsResponse<ProviderResponse> response = new ReferenceRequester(
                requestSpecification,
                ReferenceEndpoint.PROVIDERS,
                ResponseSpecs.ok()
        )
                .read(Map.of("v", "default"))
                .extract()
                .as(new TypeRef<ResultsResponse<ProviderResponse>>() {});

        return response.getResults().stream()
                .filter(provider -> !provider.isRetired())
                .map(ProviderResponse::getUuid)
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No active provider with UUID was found"
                ));
    }

    public EncounterResponse createEncounter(CreateEncounterRequest request) {
        return new CrudRequester(
                requestSpecification,
                EncounterEndpoint.CREATE,
                ResponseSpecs.created()
        )
                .create(request)
                .extract()
                .as(EncounterResponse.class);
    }

    public EncounterResponse getEncounter(String uuid) {
        return new CrudRequester(
                requestSpecification,
                EncounterEndpoint.GET_BY_UUID,
                ResponseSpecs.ok()
        )
                .get(uuid, Map.of("v", "full"))
                .extract()
                .as(EncounterResponse.class);
    }

    public List<DiagnosesResponse> getPatientDiagnoses(
            String patientUuid,
            String encounterUuid
    ) {
        ResultsResponse<DiagnosesResponse> response = new SearchRequester(
                requestSpecification,
                EncounterEndpoint.GET_DIAGNOSES,
                ResponseSpecs.ok()
        )
                .search(Map.of(
                        "patient", patientUuid,
                        "encounter", encounterUuid,
                        "v", "full"
                ))
                .extract()
                .as(new TypeRef<ResultsResponse<DiagnosesResponse>>() {});

        return response.getResults();
    }

    public void deleteDiagnosis(String uuid, String reason) {
        new CrudRequester(
                requestSpecification,
                EncounterEndpoint.DELETE_DIAGNOSIS,
                ResponseSpecs.noContent()
        )
                .delete(uuid, Map.of("reason", reason));
    }

    public void deleteEncounter(String uuid, String reason) {
        new CrudRequester(
                requestSpecification,
                EncounterEndpoint.DELETE,
                ResponseSpecs.noContent()
        )
                .delete(uuid, Map.of("reason", reason));
    }

    /**
     * Методя для получения UUID concept
     */
    public String getConceptUuid(String conceptName) {
        ResultsResponse<EncounterReferenceResponse> response = new ReferenceRequester(
                requestSpecification,
                ReferenceEndpoint.CONCEPTS,
                ResponseSpecs.ok()
        )
                .read(Map.of("q", conceptName, "v", "default"))
                .extract()
                .as(new TypeRef<ResultsResponse<EncounterReferenceResponse>>() {});

        return response.getResults().stream()
                .filter(c -> conceptName.equals(c.getDisplay()))
                .map(EncounterReferenceResponse::getUuid)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Concept not found: " + conceptName
                ));
    }
}
