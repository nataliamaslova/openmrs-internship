package org.openmrs.testing.api.visits;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;

public class Visits extends BaseApiTest {

	@Test
	@DisplayName("D-1. Открытие визита по назначенной встрече: отметка о прибытии пациента переводит встречу в CheckedIn;")
	@Tag("positive")
	public void openVisitOnAppointment(){
		//создаем пациента
		// создает встречу
		// создаем визит по назначенной встрече
	}

}
