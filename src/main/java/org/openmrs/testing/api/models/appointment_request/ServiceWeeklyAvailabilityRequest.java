package org.openmrs.testing.api.models.appointment_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceWeeklyAvailabilityRequest {

    private String dayOfWeek;
    private String startTime;
    private String endTime;
    private Integer maxAppointmentsLimit;
    private boolean voided;
}
