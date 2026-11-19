package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;

import java.util.Map;

public interface CreateReadEndpointInterface {

    ValidatableResponse create(Object model);

    ValidatableResponse get(String uuid);

    ValidatableResponse get(String uuid, Map<String, ?> queryParameters);
}
