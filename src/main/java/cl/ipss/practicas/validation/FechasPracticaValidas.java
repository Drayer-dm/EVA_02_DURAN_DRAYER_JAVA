package cl.ipss.practicas.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Anotación de clase para {@code Practica} y {@code PracticaForm} (cualquier
 * {@link ConRangoFechas}): la fecha de término debe ser
 * posterior a la fecha de inicio (igual que el CHECK de la BD).
 */
@Documented
@Constraint(validatedBy = FechasPracticaValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FechasPracticaValidas {

	String message() default "La fecha de término debe ser posterior a la fecha de inicio";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
