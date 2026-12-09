package cl.ipss.practicas.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Valida un RUT chileno con formato 12345678-9 y dígito verificador correcto
 * (módulo 11). Acepta null: la obligatoriedad se valida aparte.
 */
@Documented
@Constraint(validatedBy = RutValidator.class)
@Target({ ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface Rut {

	String message() default "El RUT no es válido (formato 12345678-9 con dígito verificador correcto)";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
