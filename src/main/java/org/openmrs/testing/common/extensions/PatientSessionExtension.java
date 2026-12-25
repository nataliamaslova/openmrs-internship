package org.openmrs.testing.common.extensions;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.common.annotations.AppointmentSession;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.storage.SessionStorage;


public class PatientSessionExtension implements
        BeforeTestExecutionCallback,
        AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(PatientSessionExtension.class);

    private static final String MANAGER_KEY = "testEntityManager";


    @Override
    public void beforeTestExecution(ExtensionContext context) {
        PatientSession annotation = context.getRequiredTestMethod()
                .getAnnotation(PatientSession.class);

        if (annotation == null) {
            return;
        }

        int patientCount = annotation.value();

        if (patientCount < 1) {
            throw new IllegalArgumentException(
                    "Количество пациентов должно быть не меньше 1"
            );
        }

        RequestSpecification requestSpecification =
                getRequestSpecification(context);

        SessionStorage.clearPatients();

        TestEntityManager entityManager =
                new TestEntityManager(requestSpecification);

        context.getStore(NAMESPACE).put(MANAGER_KEY, entityManager);

        for (int i = 0; i < patientCount; i++) {
            PatientResponse patient = entityManager.createPatient();
            SessionStorage.add(patient);
        }
    }

    private RequestSpecification getRequestSpecification(
            ExtensionContext context
    ) {
        Object testInstance = context.getRequiredTestInstance();

        if (!(testInstance instanceof RequestSpecificationProvider provider)) {
            throw new IllegalStateException(
                    "Тестовый класс должен реализовывать " +
                            RequestSpecificationProvider.class.getSimpleName()
            );
        }

        RequestSpecification requestSpecification =
                provider.getRequestSpecification();

        if (requestSpecification == null) {
            throw new IllegalStateException(
                    "RequestSpecification не инициализирован"
            );
        }

        return requestSpecification;
    }

    @Override
    public void afterEach(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(NAMESPACE);

        TestEntityManager entityManager = store.remove(
                MANAGER_KEY,
                TestEntityManager.class
        );

        boolean appointmentSession = context.getRequiredTestMethod()
                .isAnnotationPresent(AppointmentSession.class);

        try {
            if (entityManager != null) {
                // Встречи из @AppointmentSession очищает её собственное расширение.
                // Остальные встречи могли быть созданы тестом через UI.
                if (!appointmentSession) {
                    SessionStorage.getAppointments().stream()
                            .map(appointment -> appointment.getUuid())
                            .filter(uuid -> uuid != null && !uuid.isBlank())
                            .forEach(entityManager::registerAppointmentForCleanup);
                }

                // Менеджер отменит встречи, затем очистит пациента.
                entityManager.cleanup();
            }
        } finally {
            SessionStorage.clearPatients();

            // Если есть @AppointmentSession, список очищает её расширение.
            if (!appointmentSession) {
                SessionStorage.clearAppointments();
            }
        }
    }
}
