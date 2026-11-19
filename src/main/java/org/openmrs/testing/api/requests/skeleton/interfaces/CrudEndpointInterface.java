package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;

import java.util.Map;

public interface CrudEndpointInterface {

    ValidatableResponse create(Object model);

    ValidatableResponse get(String uuid);

    ValidatableResponse get(String uuid, Map<String, ?> queryParameters);

    ValidatableResponse update(String uuid, Object model);

    ValidatableResponse delete(String uuid);

    ValidatableResponse delete(String uuid, Map<String, ?> queryParameters);
}
