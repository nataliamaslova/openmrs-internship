package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class PreferredAddressResponse {
    private String uuid;
    private String display;
    private String address1;
    private String cityVillage;
    private String country;
    private String postalCode;
    private List<LinkResponse> links;
}
