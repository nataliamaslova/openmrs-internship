package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class PersonResponse extends BaseModel {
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
    private PreferredAddress preferredAddress;
    private List<PersonAttributeResponse> attributes;
    private boolean voided;
    private String birthtime;
    private boolean deathdateEstimated;
    private List<Link> links;
    private String resourceVersion;
}
