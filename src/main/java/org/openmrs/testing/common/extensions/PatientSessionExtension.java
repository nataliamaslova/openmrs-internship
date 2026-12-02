package org.openmrs.testing.common.extensions;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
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

		try {
			if (entityManager != null) {
				entityManager.cleanup();
			}
		} finally {
			SessionStorage.clearPatients();
		}
	}
}
