package cl.ipss.practicas.validation;

import java.util.Locale;
import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validador de {@link Rut}: comprueba el formato y el dígito verificador.
 */
public class RutValidator implements ConstraintValidator<Rut, String> {

	/** Mismo formato que el CHECK de la BD: 7 u 8 dígitos, guion y dígito o K mayúscula. */
	private static final Pattern FORMATO = Pattern.compile("^[0-9]{7,8}-[0-9K]$");

	@Override
	public boolean isValid(String valor, ConstraintValidatorContext contexto) {
		if (valor == null) {
			return true;
		}
		return esValido(valor);
	}

	/** Indica si el texto (ya normalizado) es un RUT con formato y dígito verificador correctos. */
	public static boolean esValido(String rut) {
		if (rut == null || !FORMATO.matcher(rut).matches()) {
			return false;
		}
		int guion = rut.indexOf('-');
		String cuerpo = rut.substring(0, guion);
		char dvIngresado = rut.charAt(guion + 1);
		return calcularDv(cuerpo) == dvIngresado;
	}

	/** Calcula el dígito verificador (módulo 11): 11 se escribe "0" y 10 se escribe "K". */
	static char calcularDv(String cuerpo) {
		int suma = 0;
		int factor = 2;
		for (int i = cuerpo.length() - 1; i >= 0; i--) {
			suma += (cuerpo.charAt(i) - '0') * factor;
			factor = (factor == 7) ? 2 : factor + 1;
		}
		int dv = 11 - (suma % 11);
		if (dv == 11) {
			return '0';
		}
		if (dv == 10) {
			return 'K';
		}
		return (char) ('0' + dv);
	}

	/**
	 * Normaliza un RUT: quita puntos y espacios, pone la K en mayúscula y quita los
	 * ceros a la izquierda del cuerpo (así 01234567-4 y 1234567-4 son el mismo RUT y la
	 * restricción UNIQUE los detecta). Devuelve null si el resultado queda vacío.
	 */
	public static String normalizar(String rut) {
		if (rut == null) {
			return null;
		}
		String limpio = rut.replace(".", "").replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
		if (limpio.isEmpty()) {
			return null;
		}
		int guion = limpio.indexOf('-');
		if (guion > 0) {
			// Deja al menos un dígito en el cuerpo
			limpio = limpio.substring(0, guion).replaceFirst("^0+(?=[0-9])", "") + limpio.substring(guion);
		}
		return limpio;
	}
}
