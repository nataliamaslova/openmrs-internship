package org.openmrs.testing.api.specs;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.config.Config;

public final class RequestSpecs {

    private RequestSpecs() {
    }

    public static RequestSpecification adminSpec() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.getProperty("host") + Config.getProperty("apiVersion"))
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setAuth(RestAssured.preemptive().basic(
                        Config.getProperty("username"), Config.getProperty("password")))
                .setConfig(RestAssuredConfig.config().logConfig(LogConfig.logConfig()
                        .enableLoggingOfRequestAndResponseIfValidationFails()
                        .blacklistHeader("Authorization")))
                .build();
    }
}
