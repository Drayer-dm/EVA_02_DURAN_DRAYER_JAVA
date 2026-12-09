package cl.ipss.practicas.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validador de {@link FechasPracticaValidas}. Si falta alguna fecha no opina
 * (de eso se encarga @NotNull) y el error se asocia al campo fechaTermino.
 */
public class FechasPracticaValidator implements ConstraintValidator<FechasPracticaValidas, ConRangoFechas> {

	@Override
	public boolean isValid(ConRangoFechas rango, ConstraintValidatorContext contexto) {
		if (rango == null || rango.getFechaInicio() == null || rango.getFechaTermino() == null) {
			return true;
		}
		if (rango.getFechaTermino().isAfter(rango.getFechaInicio())) {
			return true;
		}
		contexto.disableDefaultConstraintViolation();
		contexto.buildConstraintViolationWithTemplate(contexto.getDefaultConstraintMessageTemplate())
				.addPropertyNode("fechaTermino")
				.addConstraintViolation();
		return false;
	}
}
