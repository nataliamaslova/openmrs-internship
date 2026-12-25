package org.openmrs.testing.common.annotations;

import org.junit.jupiter.api.Order;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)// выполняем во время исполнения теста
@Target(ElementType.METHOD)// цель-метод
@Order(2)
public @interface  AppointmentSession {
    int value() default 1;
}
