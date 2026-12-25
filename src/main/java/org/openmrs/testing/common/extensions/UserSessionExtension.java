package org.openmrs.testing.common.extensions;

import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.requests.steps.UserSteps.TestUser;
import org.openmrs.testing.common.annotations.UserSession;
import org.openmrs.testing.storage.SessionStorage;

/**
 * Обработчик @UserSession: создаёт пользователей перед тестом
 * и удаляет их после теста. Устроен так же, как PatientSessionExtension
 */
public class UserSessionExtension implements
        BeforeTestExecutionCallback,
        AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(UserSessionExtension.class);

    private static final String MANAGER_KEY = "testEntityManager";

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        UserSession annotation = context.getRequiredTestMethod()
                .getAnnotation(UserSession.class);

        if (annotation == null) {
            return;
        }

        int userCount = annotation.value();

        if (userCount < 1) {
            throw new IllegalArgumentException(
                    "Количество пользователей должно быть не меньше 1"
            );
        }

        RequestSpecification requestSpecification =
                getRequestSpecification(context);

        SessionStorage.clearUsers();

        TestEntityManager entityManager =
                new TestEntityManager(requestSpecification);

        context.getStore(NAMESPACE).put(MANAGER_KEY, entityManager);

        for (int i = 0; i < userCount; i++) {
            TestUser user = entityManager.createUser();
            SessionStorage.add(user);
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

        try {
            if (entityManager != null) {
                entityManager.cleanup();
            }
        } finally {
            SessionStorage.clearUsers();
        }
    }
}
