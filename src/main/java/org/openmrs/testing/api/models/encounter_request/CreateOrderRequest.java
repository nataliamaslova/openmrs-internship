package org.openmrs.testing.api.models.encounter_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequest extends BaseModel {
    private String patient;
    private String encounter;
    private String orderer;
    private String orderType;
    private String careSetting;
    private String type;
    private String drug;
    private String dosingType;
    private double dose;
    private String doseUnits;
    private String route;
    private String frequency;
    private Double quantity;
    private String quantityUnits;
    private Integer numRefills;
    private String action;
    private String urgency;
    private String dateActivated;

}
