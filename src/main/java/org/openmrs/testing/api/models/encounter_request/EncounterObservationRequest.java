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
public class EncounterObservationRequest extends BaseModel {

    private String concept;
    private Double value;
}
