package org.openmrs.testing.api.models.appointment_request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateAppointmentRequest extends BaseModel {

    private String patientUuid;
    private String serviceUuid;
    private String locationUuid;
    private List<AppointmentProviderRequest> providers;
    private String appointmentKind;
    private String status;
    private String comments;
    private String startDateTime;
    private String endDateTime;
    private String dateAppointmentScheduled;
}
