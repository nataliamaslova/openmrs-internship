package org.openmrs.testing.api.requests.steps;

import io.restassured.common.mapper.TypeRef;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.ResultsResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_request.UpdateVisitRequest;
import org.openmrs.testing.api.models.visit_response.ReferenceResponse;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.VisitEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.ReferenceRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class VisitSteps {

    private final RequestSpecification requestSpecification;

    public VisitSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    public String getVisitTypeUuid(String typeName) {
        return findVisitType(typeName).getUuid();
    }

    public ReferenceResponse getFirstAvailableVisitType() {
        return getVisitTypes().stream()
                .filter(type -> type.getUuid() != null && !type.getUuid().isBlank())
                .filter(type -> type.getDisplay() != null && !type.getDisplay().isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Server did not return an available visit type with UUID and display"
                ));
    }

    private List<ReferenceResponse> getVisitTypes() {
        ResultsResponse<ReferenceResponse> response =
                new ReferenceRequester(
                        requestSpecification,
                        ReferenceEndpoint.VISIT_TYPES,
                        ResponseSpecs.ok()
                )
                        .read()
                        .extract()
                        .as(new TypeRef<ResultsResponse<ReferenceResponse>>() {});

        return response.getResults();
    }

    private ReferenceResponse findVisitType(String typeName) {
        return getVisitTypes().stream()
                .filter(type -> typeName.equals(type.getDisplay()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Visit type not found: " + typeName
                ));
    }

    public VisitResponse createVisit(CreateVisitRequest visitRequest) {
        return StepLogger.log("Create a visit", () -> {
            return new CrudRequester(
                    requestSpecification,
                    VisitEndpoint.CREATE,
                    ResponseSpecs.created()
            )
                    .create(visitRequest)
                    .extract()
                    .as(VisitResponse.class);
        });
    }

    public VisitResponse getVisit(String uuid) {
        return StepLogger.log("Get visit: " + uuid, () -> {
            return new CrudRequester(
                    requestSpecification,
                    VisitEndpoint.GET_BY_UUID,
                    ResponseSpecs.ok()
            )
                    .get(uuid, Map.of("v", "full"))
                    .extract()
                    .as(VisitResponse.class);
        });
    }

    public VisitResponse closeVisit(String uuid, String stopDatetime) {
        return StepLogger.log("Close visit " + uuid + " at " + stopDatetime, () -> {
            UpdateVisitRequest request = UpdateVisitRequest.builder()
                    .stopDatetime(stopDatetime)
                    .build();

            return new CrudRequester(
                    requestSpecification,
                    VisitEndpoint.UPDATE,
                    ResponseSpecs.ok()
            )
                    .update(uuid, request)
                    .extract()
                    .as(VisitResponse.class);
        });
    }

    public List<VisitResponse> getPatientVisits(String patientUuid) {
        return StepLogger.log("Get visits for patient: " + patientUuid, () -> {
            ResultsResponse<VisitResponse> response = new SearchRequester(
                    requestSpecification,
                    VisitEndpoint.GET_ALL,
                    ResponseSpecs.ok()
            )
                    .search(Map.of(
                            "patient", patientUuid,
                            "includeInactive", true,
                            "v", "full"
                    ))
                    .extract()
                    .as(new TypeRef<ResultsResponse<VisitResponse>>() {});

            return response.getResults();
        });
    }

    /**
     * Ищет визит по UUID в истории пациента, включая закрытые визиты.
     * Возвращает пустой Optional, если визит отсутствует в истории.
     */
    public Optional<VisitResponse> findPatientVisit(String patientUuid, String visitUuid) {
        return getPatientVisits(patientUuid).stream()
                .filter(visit -> visitUuid.equals(visit.getUuid()))
                .findFirst();
    }


    public void deleteVisit(String uuid, String reason) {
        StepLogger.log("Delete visit " + uuid + ": " + reason, () -> {
            new CrudRequester(
                    requestSpecification,
                    VisitEndpoint.DELETE,
                    ResponseSpecs.noContent()
            )
                    .delete(uuid, Map.of("reason", reason));
        });
    }
}
