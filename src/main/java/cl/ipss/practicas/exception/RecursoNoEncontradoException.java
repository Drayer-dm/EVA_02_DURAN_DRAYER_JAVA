package cl.ipss.practicas.exception;

/**
 * El registro pedido no existe o el usuario no puede verlo (se usa para no revelar que existe).
 */
public class RecursoNoEncontradoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RecursoNoEncontradoException(String mensaje) {
		super(mensaje);
	}
}
