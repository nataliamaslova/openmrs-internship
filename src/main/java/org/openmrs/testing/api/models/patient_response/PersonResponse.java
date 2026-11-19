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
public class PersonResponse {
    private String uuid;
    private String display;
    private String gender;
    private int age;
    private String birthdate;
    private boolean birthdateEstimated;
    private boolean dead;
    private String deathDate;
    private String causeOfDeath;
    private PreferredName preferredName;
    private PreferredAddressResponse preferredAddress;
    private List<Object> attributes;
    private boolean voided;
    private String birthtime;
    private boolean deathdateEstimated;
    private List<LinkResponse> links;
    private String resourceVersion;
}
