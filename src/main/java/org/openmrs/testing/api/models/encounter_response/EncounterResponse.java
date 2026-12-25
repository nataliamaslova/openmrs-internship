package org.openmrs.testing.api.models.encounter_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

import java.util.List;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EncounterResponse extends BaseModel {

    private String uuid;
    private EncounterReferenceResponse patient;
    private EncounterReferenceResponse visit;
    private EncounterReferenceResponse encounterType;
    private EncounterReferenceResponse location;
    private String encounterDatetime;
    private List<EncounterObservationResponse> obs;
    private List<DiagnosesResponse> diagnoses;
    private boolean voided;
}
