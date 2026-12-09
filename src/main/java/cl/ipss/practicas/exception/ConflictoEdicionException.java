package cl.ipss.practicas.exception;

/**
 * Alguien modificó el registro mientras otro usuario lo editaba (falla el bloqueo optimista).
 */
public class ConflictoEdicionException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public ConflictoEdicionException(String mensaje) {
		super(mensaje);
	}
}
