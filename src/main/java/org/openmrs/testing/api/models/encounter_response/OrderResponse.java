package org.openmrs.testing.api.models.encounter_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_response.Link;

import java.util.List;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)

public class OrderResponse extends BaseModel {
    private String uuid;
    private String orderNumber;
    private String accessionNumber;

    private ResourceReferenceResponse patient;
    private ResourceReferenceResponse concept;

    private String action;
    private ResourceReferenceResponse careSetting;
    private ResourceReferenceResponse previousOrder;

    private String dateActivated;
    private String scheduledDate;
    private String dateStopped;
    private String autoExpireDate;

    private ResourceReferenceResponse encounter;
    private ResourceReferenceResponse orderer;
    private ResourceReferenceResponse orderReason;
    private String orderReasonNonCoded;

    private OrderTypeResponse orderType;

    private String urgency;
    private String instructions;
    private String commentToFulfiller;
    private String display;

    private ResourceReferenceResponse drug;

    private String dosingType;
    private Double dose;
    private ResourceReferenceResponse doseUnits;
    private ResourceReferenceResponse frequency;

    private boolean asNeeded;
    private String asNeededCondition;

    private Double quantity;
    private ResourceReferenceResponse quantityUnits;
    private Integer numRefills;

    private String dosingInstructions;
    private Integer duration;
    private ResourceReferenceResponse durationUnits;
    private ResourceReferenceResponse route;

    private String brandName;
    private boolean dispenseAsWritten;
    private String drugNonCoded;

    private List<Link> links;
    private String type;
    private String resourceVersion;


    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResourceReferenceResponse {

        private String uuid;
        private String display;
        private List<Link> links;
    }


    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OrderTypeResponse {

        private String uuid;
        private String display;
        private String name;
        private String javaClassName;
        private boolean retired;
        private String description;
        private List<ResourceReferenceResponse> conceptClasses;
        private OrderTypeResponse parent;
        private List<Link> links;
        private String resourceVersion;
    }

}
