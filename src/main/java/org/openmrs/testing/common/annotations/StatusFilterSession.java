package org.openmrs.testing.common.annotations;

import org.junit.jupiter.api.extension.ExtendWith;
import org.openmrs.testing.common.extensions.StatusFilterSessionExtension;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@ExtendWith(StatusFilterSessionExtension.class)
public @interface StatusFilterSession {
}
