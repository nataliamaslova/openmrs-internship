package org.openmrs.testing.api.models.appointment_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAppointmentServiceRequest extends BaseModel {

    private String name;
    private String description;
    private String specialityUuid;
    private String locationUuid;
    private Integer durationMins;
    private String color;

    private List<ServiceWeeklyAvailabilityRequest> weeklyAvailability;
}
