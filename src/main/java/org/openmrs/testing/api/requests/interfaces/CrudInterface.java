package org.openmrs.testing.api.requests.interfaces;

import org.openmrs.testing.api.models.BaseModel;

public interface CrudInterface {

    Object get(String uuid);

    Object create(BaseModel model);

    Object delete(String uuid);
}
