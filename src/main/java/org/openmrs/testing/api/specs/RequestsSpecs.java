package org.openmrs.testing.api.specs;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.config.Config;

import java.util.List;

import static io.restassured.RestAssured.preemptive;

public class RequestsSpecs {

    private RequestsSpecs() {
    }

    private static RequestSpecBuilder defaultRequestSpecBuilder() {
        return new RequestSpecBuilder()
                .setBaseUri(
                        Config.getProperty("host")
                                + Config.getProperty("apiVersion")
                )
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilters(List.of(
                        new RequestLoggingFilter(),
                        new ResponseLoggingFilter()
                ));
    }

    public static RequestSpecification authAdminSpec() {
        return defaultRequestSpecBuilder()
                .setAuth(preemptive().basic(
                        Config.getProperty("admin.username"),
                        Config.getProperty("admin.password")
                ))
                .build();
    }
}