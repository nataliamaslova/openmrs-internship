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
public class EncounterProviderRequest extends BaseModel {

    private String provider;
    private String encounterRole;
}
