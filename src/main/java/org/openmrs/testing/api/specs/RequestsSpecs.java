package org.openmrs.testing.api.specs;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.config.Config;

import java.util.HashMap;
import java.util.Map;

public class RequestsSpecs {

    private static Map<String, String> authHeaders = new HashMap<>(Map.of("admin", "Basic YWRtaW46QWRtaW4xMjM="));

    private RequestsSpecs() {};

    private static RequestSpecBuilder defaultRequestSpecBuilder() {
        return new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setBaseUri(Config.getProperty("host") + Config.getProperty("apiVersion"));
    }

    private static RequestSpecification authAdminSpec() {
        return defaultRequestSpecBuilder()
                .addHeader("Authorization", authHeaders.get("admin"))
                .build();
    }

}
