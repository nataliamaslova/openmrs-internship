package org.openmrs.testing.api.specs;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.constants.Authorization;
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

    public static RequestSpecification unauthSpec() {
        return defaultRequestSpecBuilder().build();
    }

//    public static RequestSpecification adminSpec() {
//        return defaultRequestSpecBuilder()
//                .addHeader("Authorization", "Basic YWRtaW46QWRtaW4xMjM=")
//                .build();
//    }

    public static RequestSpecification authAdminSpec() {
        return defaultRequestSpecBuilder()
                .setAuth(preemptive().basic(
                        Config.getProperty("admin.username"),
                        Config.getProperty("admin.password")
                ))
                .build();
    }

    public static RequestSpecification sessionSpec(String sessionId) {
        return new RequestSpecBuilder()
                .addRequestSpecification(RequestsSpecs.unauthSpec())
                .addCookie(Authorization.SESSION_COOKIE, sessionId)
                .build();
    }
}