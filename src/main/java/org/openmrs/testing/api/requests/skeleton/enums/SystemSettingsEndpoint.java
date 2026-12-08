package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum SystemSettingsEndpoint implements Endpoint {

    SEARCH(
            "/systemsetting",
            null,
            null),

    GET_OVERLAPPING_VISITS_SETTING(
            "/systemsetting/visits.allowOverlappingVisits",
            null,
            null
    ),
    GET_SCHEDULER_MISSED(
            "/systemsetting/SchedulerMarksMissed",
            null,
            null
    ),
    GET_SCHEDULER_COMPLETE(
            "/systemsetting/SchedulerMarksComplete",
            null,
            null
    ),
    UPDATE_SETTING(
            "/systemsetting/{uuid}",
            null,
            null
    ),
    GET_TASK_DEFINITIONS(
            "/taskdefinition",
            null,
            null
    ),
    EXECUTE_TASK(
            "/taskaction",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
