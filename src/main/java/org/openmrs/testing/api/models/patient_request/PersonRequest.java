package org.openmrs.testing.api.models.patient_request;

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
public class PersonRequest extends BaseModel {
    private String gender;
    private int age;
//    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ") // for LocalDateTime
    private String birthdate;
    private boolean birthdateEstimated;
    private boolean dead;
//    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ") // for LocalDateTime
    private String deathDate;
    private String causeOfDeath;
    private List<NameRequest> names;
    private List<Address> addresses;
}
