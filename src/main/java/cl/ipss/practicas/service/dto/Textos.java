package cl.ipss.practicas.service.dto;

/**
 * Normalización de los textos que llegan en los formularios.
 */
final class Textos {

	private Textos() {
	}

	/** Quita los espacios de los extremos. Conserva null. */
	static String recortar(String texto) {
		return texto == null ? null : texto.trim();
	}

	/** Quita los espacios de los extremos y convierte el texto vacío en null (campos opcionales). */
	static String vacioANulo(String texto) {
		String recortado = recortar(texto);
		return recortado == null || recortado.isEmpty() ? null : recortado;
	}
}
