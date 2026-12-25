package org.openmrs.testing.api.models.appointment_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)

/**
 * The response model contains only the fields required for appointment-related tests.
 * Optional fields such as serviceType, provider, teleconsultation, additionalInfo,
 * extensions, priority, and reasons are intentionally not included because they are
 * not currently needed.
 *
 * Jackson ignores any additional response fields through
 * {@code @JsonIgnoreProperties(ignoreUnknown = true)}.
 */
public class AppointmentResponse extends BaseModel {

    private String uuid;
    private String appointmentNumber;

    private Long dateCreated;
    private Long dateAppointmentScheduled;

    private AppointmentPatientResponse patient;
    private AppointmentServiceResponse service;
    private AppointmentLocationResponse location;
    private List<AppointmentProviderResponse> providers;

    private Long startDateTime;
    private Long endDateTime;

    private String appointmentKind;
    private String status;
    private String comments;

    private boolean voided;
    private boolean recurring;
}
