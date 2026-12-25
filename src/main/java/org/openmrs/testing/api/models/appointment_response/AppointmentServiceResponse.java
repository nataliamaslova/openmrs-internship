package org.openmrs.testing.api.models.appointment_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
public class AppointmentServiceResponse extends BaseModel {

    private Integer appointmentServiceId;
    private String name;
    private String description;
    private AppointmentSpecialityResponse speciality;
    private String uuid;
    private String color;
}
