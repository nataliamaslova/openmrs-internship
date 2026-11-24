package org.openmrs.testing.api.models.appointment_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentSearchRequest extends BaseModel {

    private String patientUuid;
    private String startDate;
    private String endDate;
}
