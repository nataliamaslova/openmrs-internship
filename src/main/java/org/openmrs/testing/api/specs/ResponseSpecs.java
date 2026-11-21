package org.openmrs.testing.api.specs;

import io.restassured.builder.ResponseSpecBuilder;

public class ResponseSpecs {

    private ResponseSpecs() {};

    private static ResponseSpecBuilder defaultResponseBuilder() {
        return new ResponseSpecBuilder();
    }

}
