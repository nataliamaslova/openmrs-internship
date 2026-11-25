package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum AppointmentEndpoint implements Endpoint {
    CREATE_OR_UPDATE(
            "/appointment",
            null,
            null
    ),
    GET_BY_UUID(
            "/appointments/{uuid}",
            null,
            null
    ),
    GET_ALL_FOR_DATE(
<<<<<<< Updated upstream
            "/appointment/all",
            null,
            null
=======
        "/appointment/all",          // исправление от Жуковой СЮ
        null,
        null
>>>>>>> Stashed changes
    ),
    SEARCH(
            "/appointments/search",
            null,
            null
    ),
    CHECK_CONFLICTS(
            "/appointments/conflicts",
            null,
            null
    ),
    CHANGE_STATUS(
           "/appointments/{uuid}/status-change",
           null,
           null
    ),
    UNDO_STATUS_CHANGE(
            "/appointment/undoStatusChange/{uuid}",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
