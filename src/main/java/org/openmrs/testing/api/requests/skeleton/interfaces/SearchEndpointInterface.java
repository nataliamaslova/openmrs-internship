package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;

import java.util.Map;

public interface SearchEndpointInterface {

    ValidatableResponse search(Map<String, ?> queryParameters);
}
