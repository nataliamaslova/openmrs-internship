package org.openmrs.testing.common.extensions;

import io.restassured.specification.RequestSpecification;

public interface RequestSpecificationProvider {
    RequestSpecification getRequestSpecification();

}
