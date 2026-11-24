package org.openmrs.testing.api.models.encounter_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateEncounterRequest extends BaseModel {

    private String patient;
    private String visit;
    private String encounterType;
    private String location;
    private String encounterDatetime;
    private List<EncounterProviderRequest> encounterProviders;
    private List<EncounterObservationRequest> obs;
}
