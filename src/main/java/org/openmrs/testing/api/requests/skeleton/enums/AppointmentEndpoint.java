package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.AppointmentStatusChangeRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentServiceRequest;
import org.openmrs.testing.api.models.appointment_request.CreateRecurringAppointmentsRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.AppointmentServiceResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringAppointmentResponse;
import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum AppointmentEndpoint implements Endpoint {
    CREATE_OR_UPDATE(
            "/appointment",
            CreateAppointmentRequest.class,
            AppointmentResponse.class
    ),
    GET_BY_UUID(
            "/appointments/{uuid}",
            null,
            AppointmentResponse.class
    ),
    GET_ALL_FOR_DATE(
            "/appointment/all",
            null,
            null
    ),
    SEARCH(
            "/appointments/search",
            AppointmentSearchRequest.class,
            null
    ),
    CHECK_CONFLICTS(
            "/appointments/conflicts",
            CreateAppointmentRequest.class,
            null
    ),
    CHANGE_STATUS(
           "/appointments/{uuid}/status-change",
           AppointmentStatusChangeRequest.class,
           AppointmentResponse.class
    ),
    UNDO_STATUS_CHANGE(
            "/appointment/undoStatusChange/{uuid}",
            null,
            null
    ),
    GET_ALL_SERVICES_FULL(
            "/appointmentService/all/full",
            null,
            null
    ),
    CREATE_SERVICE(
            "/appointmentService",
            CreateAppointmentServiceRequest.class,
            AppointmentServiceResponse.class
    ),
    DELETE_SERVICE(
            "/appointmentService",
            null,
            AppointmentServiceResponse.class
    ),
    CREATE_RECURRING(
            "/recurring-appointments",
            CreateRecurringAppointmentsRequest.class,
            RecurringAppointmentResponse.class
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
