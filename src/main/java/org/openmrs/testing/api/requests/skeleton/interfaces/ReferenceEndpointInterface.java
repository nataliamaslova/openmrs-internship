package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;

import java.util.Map;

public interface ReferenceEndpointInterface {

    ValidatableResponse read();

    ValidatableResponse read(Map<String, ?> queryParameters);

    ValidatableResponse read(
            Map<String, ?> pathParameters,
            Map<String, ?> queryParameters
    );
}
