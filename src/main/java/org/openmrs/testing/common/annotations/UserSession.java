package org.openmrs.testing.common.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Создаёт перед тестом n пользователей без ролей и удаляет их после теста.
 * Пользователи доступны через SessionStorage.getUser(n)
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface UserSession {
    int value() default 1;
}
