package org.openmrs.testing.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

public class PatientDidNotShowUiTest extends BaseUiTest {

	@Test
	@DisplayName("F-3.Путь «пациент не явился»: регистрация → встреча → отметка\n" +
			"Missed → визит не создаётся, пациент доступен для повторной\n" +
			"записи")
	@Tag("positive")
	@Tag("hight")
	public void patientDidNotShow(){

	}
}
