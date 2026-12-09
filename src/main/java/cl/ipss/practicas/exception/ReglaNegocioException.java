package cl.ipss.practicas.exception;

/**
 * Se incumple una regla de negocio. El mensaje está pensado para mostrárselo al usuario tal cual.
 */
public class ReglaNegocioException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public ReglaNegocioException(String mensaje) {
		super(mensaje);
	}

	/** Conserva la causa original (por ejemplo el error de la BD) para poder diagnosticar. */
	public ReglaNegocioException(String mensaje, Throwable causa) {
		super(mensaje, causa);
	}
}
