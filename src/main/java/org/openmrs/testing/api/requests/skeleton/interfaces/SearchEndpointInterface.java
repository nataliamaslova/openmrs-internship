package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;
import org.openmrs.testing.api.models.BaseModel;
import java.util.Map;

public interface SearchEndpointInterface {

    // GET-поиск с query-параметрами
    ValidatableResponse search(Map<String, ?> queryParameters);

    // POST-поиск с JSON-телом запроса
    ValidatableResponse search(BaseModel model);
}
