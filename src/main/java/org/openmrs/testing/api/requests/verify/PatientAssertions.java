package org.openmrs.testing.api.requests.verify;

import io.restassured.response.Response;
import org.apache.http.HttpStatus;
import org.assertj.core.api.SoftAssertions;
import org.openmrs.testing.api.models.error_response.ApiErrorResponse;
import org.openmrs.testing.api.models.error_response.ErrorDetails;
import org.openmrs.testing.api.models.error_response.FieldError;
import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_response.IdentifierResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonResponse;
import org.openmrs.testing.api.models.patient_response.PreferredAddress;
import org.openmrs.testing.api.models.patient_response.PreferredName;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверки регистрации пациента. Используют общий SoftAssertions теста;
 * жёсткие проверки остаются там, где без них дальше проверять нечего
 */
public class PatientAssertions {

    private final SoftAssertions softly;

    public PatientAssertions(SoftAssertions softly) {
        this.softly = softly;
    }

    /**
     * Сохранённая карточка совпадает с запросом: активна, пол, дата рождения (если была),
     * признаки birthdateEstimated и dead, имя, единственный идентификатор
     */
    public void savedAsRequested(PatientRequest expected, PatientResponse saved) {
        assertThat(saved).as("saved patient").isNotNull();
        softly.assertThat(saved.isVoided()).as("patient is active").isFalse();

        PersonRequest expectedPerson = expected.getPerson();
        PersonResponse savedPerson = saved.getPerson();
        assertThat(savedPerson).as("person").isNotNull();
        softly.assertThat(savedPerson.getGender()).as("gender").isEqualTo(expectedPerson.getGender());
        if (expectedPerson.getBirthdate() != null) {
            softly.assertThat(savedPerson.getBirthdate()).as("birthdate").startsWith(expectedPerson.getBirthdate());
        }
        softly.assertThat(savedPerson.isBirthdateEstimated()).as("birthdateEstimated")
                .isEqualTo(expectedPerson.isBirthdateEstimated());
        softly.assertThat(savedPerson.isDead()).as("dead").isEqualTo(expectedPerson.isDead());

        NameRequest expectedName = expectedPerson.getNames().getFirst();
        PreferredName savedName = savedPerson.getPreferredName();
        assertThat(savedName).as("name").isNotNull();
        softly.assertThat(savedName.getGivenName()).as("givenName").isEqualTo(expectedName.getGivenName());
        softly.assertThat(savedName.getFamilyName()).as("familyName").isEqualTo(expectedName.getFamilyName());

        IdentifierRequest expectedIdentifier = expected.getIdentifiers().getFirst();
        assertThat(saved.getIdentifiers()).as("identifiers").hasSize(1);
        IdentifierResponse savedIdentifier = saved.getIdentifiers().getFirst();
        softly.assertThat(savedIdentifier.getIdentifier()).as("identifier").isEqualTo(expectedIdentifier.getIdentifier());
        assertThat(savedIdentifier.getIdentifierType()).as("identifierType").isNotNull();
        softly.assertThat(savedIdentifier.getIdentifierType().getUuid()).as("identifierType uuid")
                .isEqualTo(expectedIdentifier.getIdentifierType());
        softly.assertThat(savedIdentifier.isPreferred()).as("preferred identifier").isTrue();
    }

    /** Адрес сохранён так, как был отправлен */
    public void addressSavedAsRequested(PatientRequest expected, PatientResponse saved) {
        Address expectedAddress = expected.getPerson().getAddresses().getFirst();
        PreferredAddress savedAddress = saved.getPerson().getPreferredAddress();
        assertThat(savedAddress).as("address").isNotNull();
        softly.assertThat(savedAddress.getAddress1()).as("address1").isEqualTo(expectedAddress.getAddress1());
        softly.assertThat(savedAddress.getCityVillage()).as("cityVillage").isEqualTo(expectedAddress.getCityVillage());
        softly.assertThat(savedAddress.getCountry()).as("country").isEqualTo(expectedAddress.getCountry());
        softly.assertThat(savedAddress.getPostalCode()).as("postalCode").isEqualTo(expectedAddress.getPostalCode());
    }

    /** Среди атрибутов человека есть значение, например номер телефона */
    public void attributeSaved(PatientResponse saved, String value, String description) {
        softly.assertThat(saved.getPerson().getAttributes())
                .as(description + " attribute")
                .extracting(attribute -> (Object) ((Map<?, ?>) attribute).get("value"))
                .contains(value);
    }

    /** Отказ с кодом 400 и разобранным телом ошибки; без них дальше проверять нечего */
    public ErrorDetails rejectedWithBadRequest(Response response) {
        assertThat(response.statusCode()).as("HTTP status").isEqualTo(HttpStatus.SC_BAD_REQUEST);
        ErrorDetails error = response.as(ApiErrorResponse.class).getError();
        assertThat(error).as("error in the response body").isNotNull();
        return error;
    }

    /** Сообщение об ошибке не пустое и указывает на поле (по имени, коду или тексту) */
    public void errorPointsTo(ErrorDetails error, String field) {
        softly.assertThat(error.getMessage()).as("error message").isNotBlank();
        softly.assertThat(error.describe())
                .as("the error points to the field '%s'", field)
                .containsIgnoringCase(field);
    }

    /** Есть ошибки по полю birthdate, и у каждой есть текст */
    public void birthdateRejected(ErrorDetails error) {
        softly.assertThat(error.getBirthdateErrors())
                .as("birthdate field errors")
                .isNotEmpty()
                .extracting(FieldError::getMessage)
                .allSatisfy(message -> assertThat(message).isNotBlank());
    }
}
