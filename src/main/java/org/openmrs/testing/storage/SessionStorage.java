package org.openmrs.testing.storage;

import org.openmrs.testing.api.models.patient_response.PatientResponse;

import java.util.List;
import java.util.ArrayList;

public class SessionStorage {
	private static final ThreadLocal<List<PatientResponse>> PATIENTS =
			ThreadLocal.withInitial(ArrayList::new);

	private SessionStorage() {
	}

	public static void add(PatientResponse patient) {
		PATIENTS.get().add(patient);
	}

	/**
	 * Нумерация пациентов начинается с 1.
	 */
	public static PatientResponse getPatient(int number) {
		List<PatientResponse> patients = PATIENTS.get();

		if (number < 1 || number > patients.size()) {
			throw new IllegalStateException(
					"Пациент №" + number + " не найден. Создано пациентов: "
							+ patients.size()
			);
		}

		return patients.get(number - 1);
	}

	public static PatientResponse getPatient() {
		return getPatient(1);
	}

	public static List<PatientResponse> getPatients() {
		return List.copyOf(PATIENTS.get());
	}

	public static void clear() {
		PATIENTS.remove();
	}
}
