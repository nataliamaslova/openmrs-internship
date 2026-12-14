package org.openmrs.testing.api;

import io.restassured.specification.RequestSpecification;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openmrs.testing.api.specs.RequestsSpecs;
import org.openmrs.testing.common.extensions.AppointmentSessionExtension;
import org.openmrs.testing.common.extensions.PatientSessionExtension;
import org.openmrs.testing.common.extensions.RequestSpecificationProvider;
import org.openmrs.testing.common.extensions.TimingExtension;
import org.openmrs.testing.common.extensions.UserSessionExtension;
import org.openmrs.testing.common.extensions.VisitSessionExtension;

@ExtendWith(PatientSessionExtension.class)
@ExtendWith(AppointmentSessionExtension.class)
@ExtendWith(VisitSessionExtension.class)
@ExtendWith(UserSessionExtension.class)
@ExtendWith(TimingExtension.class)
public class BaseApiTest implements RequestSpecificationProvider {
    protected SoftAssertions softly;
    protected RequestSpecification requestSpecification;
    protected TestEntityManager entities;

    @Override
    public RequestSpecification getRequestSpecification() {
        return requestSpecification;
    }

    @BeforeEach
    public void beforeTest() {
        softly = new SoftAssertions();
        requestSpecification = RequestsSpecs.authAdminSpec();
        entities = new TestEntityManager(requestSpecification);

    }

    @AfterEach
    public void afterTest() {
        try {
            if (entities != null) {
                entities.cleanup();
            }
        } finally {
            softly.assertAll();
        }
    }
}
