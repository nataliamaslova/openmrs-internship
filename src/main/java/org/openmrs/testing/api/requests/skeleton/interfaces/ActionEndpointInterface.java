package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;
import org.openmrs.testing.api.models.BaseModel;
import java.util.Map;

public interface ActionEndpointInterface {
    ValidatableResponse execute(String uuid, BaseModel model);
    ValidatableResponse execute(Map<String, ?> pathParameters, BaseModel model);
}
