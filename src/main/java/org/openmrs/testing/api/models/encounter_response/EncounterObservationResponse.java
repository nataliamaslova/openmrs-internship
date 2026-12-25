package org.openmrs.testing.api.models.encounter_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EncounterObservationResponse extends BaseModel {

    private String uuid;
    private EncounterReferenceResponse concept;
    private Double value;
    private boolean voided;
}
