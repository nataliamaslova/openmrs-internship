package org.openmrs.testing.api.specs;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.config.Config;

import java.util.List;

import static io.restassured.RestAssured.preemptive;
import static org.openmrs.testing.api.constants.AuthorizationConstants.SESSION_COOKIE;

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
                        new ResponseLoggingFilter(),
                        new AllureRestAssured()
                ));
    }

    public static RequestSpecification unauthSpec() {
        return defaultRequestSpecBuilder().build();
    }

     public static RequestSpecification authAdminSpec() {
        return defaultRequestSpecBuilder()
                .setAuth(preemptive().basic(
                        Config.getProperty("admin.username"),
                        Config.getProperty("admin.password")
                ))
                .build();
    }

    /** Без логина и пароля, только с cookie сессии:
     * так клиент, уже вошедший в систему, обращается к API */
    public static RequestSpecification sessionSpec(String sessionId) {
        return defaultRequestSpecBuilder()
                .addCookie(SESSION_COOKIE, sessionId)
                .build();
    }
}
