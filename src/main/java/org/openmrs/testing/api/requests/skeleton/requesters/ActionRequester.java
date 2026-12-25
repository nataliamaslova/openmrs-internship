package org.openmrs.testing.api.requests.skeleton.requesters;

import org.openmrs.testing.api.requests.skeleton.HttpRequest;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.interfaces.ActionEndpointInterface;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.Map;
import static io.restassured.RestAssured.given;

public class ActionRequester extends HttpRequest
        implements ActionEndpointInterface {

    public ActionRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public ValidatableResponse execute(String uuid, BaseModel model) {
        return execute(Map.of("uuid", uuid), model);
    }

    @Override
    public ValidatableResponse execute(
            Map<String, ?> pathParameters,
            BaseModel model
    ) {
        return StepLogger.log("POST request to " + endpoint.getUrl(), () -> {
            RequestSpecification request = given()
                    .spec(requestSpecification)
                    .pathParams(pathParameters);

            if (model == null) {
                request.body("{}");
            } else {
                request.body(model);
            }

            return request
                    .when()
                    .post(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }
}
