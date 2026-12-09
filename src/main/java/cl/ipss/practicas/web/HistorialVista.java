package cl.ipss.practicas.web;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import cl.ipss.practicas.model.document.BitacoraCambio;
import cl.ipss.practicas.web.dto.EntradaHistorial;

/**
 * Convierte la bitácora de MongoDB en líneas legibles para la pantalla de detalle.
 * Compara las claves de los datos anteriores y nuevos y muestra solo los nombres
 * de los campos que cambiaron (nunca los valores ni los nombres internos).
 */
public final class HistorialVista {

	private static final ZoneId ZONA_CHILE = ZoneId.of("America/Santiago");
	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
			.withZone(ZONA_CHILE);

	/** Nombre interno del campo en la bitácora -> nombre legible. */
	private static final Map<String, String> NOMBRES = nombres();

	private HistorialVista() {
	}

	private static Map<String, String> nombres() {
		Map<String, String> m = new LinkedHashMap<>();
		m.put("estudianteId", "Estudiante");
		m.put("empresaId", "Empresa");
		m.put("jefeDirectoId", "Jefe directo");
		m.put("profesorId", "Profesor supervisor");
		m.put("fechaInicio", "Fecha de inicio");
		m.put("fechaTermino", "Fecha de término");
		m.put("descripcionActividades", "Descripción de actividades");
		m.put("estado", "Estado");
		m.put("observaciones", "Observaciones");
		return m;
	}

	/** Mantiene el orden recibido (el repositorio entrega del más reciente al más antiguo). */
	public static List<EntradaHistorial> construir(List<BitacoraCambio> cambios) {
		return cambios.stream().map(HistorialVista::entrada).toList();
	}

	private static EntradaHistorial entrada(BitacoraCambio c) {
		String fecha = c.getFecha() == null ? "—" : FORMATO.format(c.getFecha());
		String usuario = c.getUsuario() == null || c.getUsuario().isBlank() ? "—" : c.getUsuario();
		String operacion;
		List<String> campos = List.of();
		if (c.getOperacion() == null) {
			operacion = "Modificada";
		} else {
			switch (c.getOperacion()) {
				case CREAR -> operacion = "Creada";
				case ELIMINAR -> operacion = "Eliminada";
				default -> {
					operacion = "Actualizada";
					campos = camposCambiados(c.getDatosAnteriores(), c.getDatosNuevos());
				}
			}
		}
		return new EntradaHistorial(fecha, usuario, operacion, campos);
	}

	/** Campos cuyo valor es distinto entre "antes" y "después", con su nombre legible. */
	static List<String> camposCambiados(Map<String, Object> antes, Map<String, Object> despues) {
		Map<String, Object> a = antes == null ? Map.of() : antes;
		Map<String, Object> d = despues == null ? Map.of() : despues;
		Set<String> claves = new LinkedHashSet<>(NOMBRES.keySet());
		claves.addAll(a.keySet());
		claves.addAll(d.keySet());
		return claves.stream()
				.filter(k -> !Objects.equals(texto(a.get(k)), texto(d.get(k))))
				// Una clave desconocida no se muestra tal cual (no se filtran nombres internos)
				.map(k -> NOMBRES.getOrDefault(k, "Otro dato"))
				.distinct()
				.toList();
	}

	// Se compara como texto: un id puede volver de Mongo como Integer o Long
	private static String texto(Object valor) {
		return valor == null ? null : valor.toString();
	}
}
