package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;
import org.openmrs.testing.api.models.BaseModel;
import java.util.Map;

public interface CrudEndpointInterface {
    ValidatableResponse create(BaseModel model);
    ValidatableResponse get(String uuid);
    ValidatableResponse get(String uuid, Map<String, ?> queryParameters);
    ValidatableResponse update(String uuid, BaseModel model);
    ValidatableResponse delete(String uuid);
    ValidatableResponse delete(String uuid, Map<String, ?> queryParameters);
    ValidatableResponse delete(Map<String, ?> queryParameters);
}
