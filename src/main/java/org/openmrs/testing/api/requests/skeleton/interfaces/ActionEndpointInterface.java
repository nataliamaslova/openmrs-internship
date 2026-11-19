package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;

import java.util.Map;

public interface ActionEndpointInterface {

    ValidatableResponse execute(Map<String, ?> pathParameters, Object model);
}
