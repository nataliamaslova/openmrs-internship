package org.openmrs.testing.api.models.appointment_response;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AppointmentPatientResponse extends BaseModel {

    //we can name fields only in camelCase
    @JsonProperty("OpenMRSID")
    private String openMRSID;

    private String identifier;
    private String gender;
    private String name;
    private String uuid;
    private Long birthDate;
    private Integer age;
}
