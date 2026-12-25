package org.openmrs.testing.api.generators;


import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.constants.PersonAttributeTypeNames;


import org.openmrs.testing.api.models.appointment_request.AppointmentProviderRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;

import org.openmrs.testing.api.models.auth_request.UserRequest;
import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonAttributeRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.requests.steps.PatientSteps;



import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * сборка валидных  и намеренно невалидных OpenMRS-запросов
 * Фабрика не обращается к API сама.
 * Она получает реальные идентификаторы через параметры. Благодаря этому её можно использовать с
 * любыми  requester'ами и steps.
 */
public final class TestDataFactory {
    private static final DateTimeFormatter API_DATE_TIME_FORMATTER =
            DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private static final int APPOINTMENT_DURATION_MINUTES = 30;

    private final PatientSteps patientSteps;

    public TestDataFactory(RequestSpecification requestSpecification) {
        this.patientSteps = new PatientSteps(requestSpecification);
    }


    /**
     * identifier должен быть допустимым идентификатором пациента.
     * identifierTypeUuid и locationUuid должны существовать на стенде.
     */
    public PatientRequest validPatientRequest() {
        /*
         * Внутри PatientSteps выполняются:
         * 1. Поиск identifier source.
         * 2. Поиск location.
         * 3. Генерация identifier.
         */
        IdentifierRequest identifier = patientSteps.preparePatientIdentifier();

        return PatientRequest.builder()
                .identifiers(List.of(identifier))
                .person(validPersonRequest())
                .build();
    }

    private PersonRequest validPersonRequest() {
        return PersonRequest.builder()
                .gender(RandomData.randomElement(List.of("M", "F")))
                .birthdate(RandomData.randomPastDate().toString())
                .birthdateEstimated(false)
                .dead(false)
                .names(List.of(randomName()))
                .addresses(List.of(randomAddress()))
                .build();
    }

    public PatientResponse createPatient() {
        PatientRequest request = validPatientRequest();
        return patientSteps.createPatient(request);
    }
  
  public PatientRequest patientWithBirthdateMoreThan140YearsAgo() {
    PatientRequest patient = validPatientRequest();
    patient.getPerson().setBirthdate(
            RandomData.randomBirthdateMoreThan140YearsAgo().toString()
    );
    return patient;
}

public PatientRequest patientWithSpecialCharactersInName(String givenName, String familyName) {
    PatientRequest patient = validPatientRequest();
    NameRequest name = patient.getPerson().getNames().getFirst();
    name.setGivenName(givenName);
    name.setFamilyName(familyName);
    return patient;
}



    /**
     * Только обязательные поля по документации REST API:
     * идентификатор, имя и фамилия, пол. Без даты рождения, адреса и атрибутов
     */
    public PatientRequest patientWithRequiredFieldsOnly() {
        PatientRequest valid = validPatientRequest();
        return PatientRequest.builder()
                .identifiers(valid.getIdentifiers())
                .person(PersonRequest.builder()
                        .gender(valid.getPerson().getGender())
                        .names(valid.getPerson().getNames())
                        .build())
                .build();
    }

    /** Дата рождения — завтра по UTC: ближайшая дата в будущем */
    public PatientRequest patientWithBirthdateInFuture() {
        PatientRequest patient = validPatientRequest();
        patient.getPerson().setBirthdate(RandomData.tomorrowUtc().toString());
        return patient;
    }

    /**
     * Валидный пациент с номером телефона в атрибуте «Telephone Number».
     * Тип атрибута находится на стенде через PatientSteps, так же как идентификатор в validPatientRequest()
     */
    public PatientRequest patientWithPhone(String phone) {
        PatientRequest patient = validPatientRequest();
        patient.getPerson().setAttributes(List.of(telephoneNumberAttribute(phone)));
        return patient;
    }

    /**
     * Генерирует данные персоны с телефоном без идентификатора пациента.
     * Подходит для UI-регистрации, где OpenMRS назначает идентификатор самостоятельно.
     */
    public PersonRequest validPersonWithPhone() {
        PersonRequest person = validPersonRequest();

        NameRequest name = person.getNames().getFirst();
        name.setFamilyName(uniqueFamilyName(name.getFamilyName()));

        person.setAttributes(List.of(telephoneNumberAttribute(RandomData.randomDigits(10))));
        return person;
    }

    private PersonAttributeRequest telephoneNumberAttribute(String phone) {
        return PersonAttributeRequest.builder()
                .attributeType(patientSteps.findPersonAttributeTypeUuid(PersonAttributeTypeNames.TELEPHONE_NUMBER))
                .value(phone)
                .build();
    }


    //уже генерирует имя, фамилию и адрес через validPatientRequest()
    public PatientRequest patientWithAttribute(String attributeTypeName, String value) {
        PatientRequest patient = validPatientRequest();

        PersonAttributeRequest attribute = PersonAttributeRequest.builder()
                .attributeType(patientSteps.findPersonAttributeTypeUuid(attributeTypeName))
                .value(value)
                .build();

        patient.getPerson().setAttributes(List.of(attribute));
        return patient;
    }

    //передаём patientWithAttribute сгенерированный email и добавляем среднее имя
    public PatientRequest patientWithEmailAndMiddleName() {
        PatientRequest patient = patientWithAttribute(PersonAttributeTypeNames.EMAIL, RandomData.randomEmail());
        NameRequest name = patient.getPerson().getNames().getFirst();
        name.setMiddleName(RandomData.randomFromRegex("[A-Za-z]{5,10}"));
        return patient;
    }

    public NameRequest generateNewFullName(PatientRequest originalRequest) {
        NameRequest originalName = originalRequest.getPerson().getNames().getFirst();
        NameRequest updatedName;

        do {
            updatedName = randomName();
            updatedName.setMiddleName(RandomData.randomFromRegex("[A-Za-z]{5,10}"));
        } while (updatedName.getGivenName().equals(originalName.getGivenName())
                || updatedName.getMiddleName().equals(originalName.getMiddleName())
                || updatedName.getFamilyName().equals(originalName.getFamilyName()));

        return updatedName;
    }

    public Address generateNewAddress(PatientRequest originalRequest) {
        Address originalAddress = originalRequest.getPerson().getAddresses().getFirst();
        Address updatedAddress;

        do {
            updatedAddress = randomAddress();
            updatedAddress.setCountry(RandomData.randomFromRegex("[A-Za-z]{5,10}"));
        } while (updatedAddress.getAddress1().equals(originalAddress.getAddress1())
                || updatedAddress.getCityVillage().equals(originalAddress.getCityVillage())
                || updatedAddress.getCountry().equals(originalAddress.getCountry())
                || updatedAddress.getPostalCode().equals(originalAddress.getPostalCode()));

        return updatedAddress;
    }

    public PersonAttributeRequest generateNewEmail(PatientRequest originalRequest) {
        PersonAttributeRequest originalEmail = originalRequest.getPerson().getAttributes().getFirst();
        String newEmail;

        do {
            newEmail = RandomData.randomEmail();
        } while (newEmail.equals(originalEmail.getValue()));

        return PersonAttributeRequest.builder()
                .attributeType(originalEmail.getAttributeType())
                .value(newEmail)
                .build();
    }

    public PatientRequest patientWithPostalCode(String postalCode) {
        PatientRequest patient = validPatientRequest();
        patient.getPerson().getAddresses().getFirst().setPostalCode(postalCode);
        return patient;
    }

    public PatientRequest patientWithFieldLength(PatientLengthField field, int length) {
        if (field == PatientLengthField.PHONE) {
            return patientWithAttribute(PersonAttributeTypeNames.TELEPHONE_NUMBER, "+7" + RandomData.randomDigits(length - 2));
        }
        if (field == PatientLengthField.EMAIL) {
            String suffix = "@example.com";
            String email = RandomData.randomFromRegex("[a-z]{" + (length - suffix.length()) + "}") + suffix;
            return patientWithAttribute(PersonAttributeTypeNames.EMAIL, email);
        }
        if (field == PatientLengthField.POSTAL_CODE) {
            return patientWithPostalCode(RandomData.randomDigits(length));
        }


        PatientRequest patient = validPatientRequest();
        PersonRequest person = patient.getPerson();
        String value = RandomData.randomFromRegex("[A-Za-z]{" + length + "}");

        switch (field) {
            case GIVEN_NAME -> person.getNames().getFirst().setGivenName(value);
            case FAMILY_NAME -> person.getNames().getFirst().setFamilyName(value);
            case ADDRESS_LINE_1 -> person.getAddresses().getFirst().setAddress1(value);
            case CITY_VILLAGE -> person.getAddresses().getFirst().setCityVillage(value);
            case COUNTRY -> person.getAddresses().getFirst().setCountry(value);
            case PATIENT_IDENTIFIER ->
                    patient.getIdentifiers().getFirst().setIdentifier(RandomData.randomOpenMrsIdentifier(length));
            default ->
                    throw new IllegalArgumentException("Unsupported patient length field: " + field);
        }

        return patient;
    }


    /**
     * Все UUID и справочные значения appointmentKind/status
     * должны быть допустимы для текущего стенда.
     */
    public static CreateAppointmentRequest validAppointmentRequest(
            String patientUuid,
            String serviceUuid,
            String locationUuid,
            String providerUuid,
            String appointmentKind,
            String status
    ) {
        OffsetDateTime start = RandomData.randomFutureDateTime()
                .atOffset(ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.SECONDS);

        OffsetDateTime end = start.plusMinutes(APPOINTMENT_DURATION_MINUTES);

        AppointmentProviderRequest provider = AppointmentProviderRequest.builder()
                .uuid(providerUuid)
                .build();

        return CreateAppointmentRequest.builder()
                .patientUuid(patientUuid)
                .serviceUuid(serviceUuid)
                .locationUuid(locationUuid)
                .providers(List.of(provider))
                .appointmentKind(appointmentKind)
                .status(status)
                .comments("API autotest " + RandomData.randomString())
                .startDateTime(format(start))
                .endDateTime(format(end))
                .build();
    }

    /**
     * Создаёт валидный запрос встречи с заданным временным интервалом.
     */
    public static CreateAppointmentRequest validAppointmentRequest(
            String patientUuid,
            String serviceUuid,
            String locationUuid,
            String providerUuid,
            String appointmentKind,
            String status,
            OffsetDateTime start,
            OffsetDateTime end) {

        CreateAppointmentRequest request = validAppointmentRequest(
                patientUuid,
                serviceUuid,
                locationUuid,
                providerUuid,
                appointmentKind,
                status
        );

        request.setStartDateTime(format(start));
        request.setEndDateTime(format(end));

        return request;
    }

    public static CreateVisitRequest validVisitRequest(
            String patientUuid,
            String visitTypeUuid,
            String locationUuid
    ) {
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.SECONDS);

        return CreateVisitRequest.builder()
                .patient(patientUuid)
                .visitType(visitTypeUuid)
                .startDatetime(format(start))
                .location(locationUuid)
                .encounters(List.of())
                .build();
    }

    /**
     * Пользователь без ролей. Логин и пароль генерируются по @GenerateRules в UserRequest,
     * человека (person) собираем здесь.
     * Пароль из запроса нужно сохранить: сервер его не возвращает
     */
    public static UserRequest validUserRequest() {
        UserRequest request = RandomModelGenerator.generateByRules(UserRequest.class);

        request.setPerson(PersonRequest.builder()
                .gender(RandomData.randomElement(List.of("M", "F")))
                .names(List.of(randomName()))
                .build());

        return request;
    }

    private static NameRequest randomName() {
        /*
         * NameRequest не содержит ссылок на другие сущности,
         * поэтому здесь можно использовать reflection-генератор.
         * Значения givenName и familyName будут созданы по @GenerateRules.
         */
        return RandomModelGenerator.generate(NameRequest.class);
    }

    private static String uniqueFamilyName(String familyName) {
        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 10);

        String prefix = familyName.substring(0, Math.min(familyName.length(), 5));
        return prefix + suffix;
    }

    private static Address randomAddress() {
        return Address.builder()
                .address1("Test street " + RandomData.randomInt(1, 1_000))
                .cityVillage("Test city " + RandomData.randomString())
                .country("Test country")
                .postalCode(RandomData.randomDigits(6))
                .build();
    }

    private static String format(OffsetDateTime dateTime) {
        return API_DATE_TIME_FORMATTER.format(dateTime);
    }

}
