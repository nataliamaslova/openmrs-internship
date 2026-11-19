package org.openmrs.testing.api.requests.interfaces;

import io.restassured.response.ValidatableResponse;
import org.openmrs.testing.api.models.BaseModel;

public interface CrudInterface {

    ValidatableResponse get(String uuid);

    ValidatableResponse create(BaseModel model);

    ValidatableResponse delete(String uuid);
}
