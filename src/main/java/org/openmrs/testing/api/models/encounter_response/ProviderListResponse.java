package org.openmrs.testing.api.models.encounter_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.reference_response.ProviderResponse;


@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)

public class ProviderListResponse extends BaseListResponse<ProviderResponse> {

}
