package org.openmrs.testing.api.models.patient_request;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PersonAttributeRequest {
    private String attributeType;
    private String value;
}

/*
attributeType говорит OpenMRS, что это за свойство, а value — какое значение мы передаём.
В нашем тесте это телефон со значением abc. Если на стенде найдётся тип для email, тот же класс подойдёт и для него.
 Почтовый индекс уже передаётся через Address.

Address описывает один элемент person.addresses, а PersonAttributeRequest — один элемент person.attributes.
Сейчас у меня есть класс, из которого можно собрать этот элемент.
 */
