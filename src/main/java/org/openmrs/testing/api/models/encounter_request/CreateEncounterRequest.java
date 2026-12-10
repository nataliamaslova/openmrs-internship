package org.openmrs.testing.api.models.encounter_request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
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
@JsonInclude(JsonInclude.Include.NON_NULL)

public class CreateEncounterRequest extends BaseModel {

    private String patient;
    private String visit;
    private String encounterType;
    private String location;
    private String encounterDatetime;
    private List<EncounterProviderRequest> encounterProviders;
    private List<EncounterObservationRequest> obs;
}
