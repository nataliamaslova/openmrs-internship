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
public class CreateRecurringAppointmentsRequest extends BaseModel {

    private CreateAppointmentRequest appointmentRequest;
    private RecurringPatternRequest recurringPattern;
}
