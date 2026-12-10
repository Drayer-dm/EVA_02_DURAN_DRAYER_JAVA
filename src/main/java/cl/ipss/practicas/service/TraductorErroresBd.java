package cl.ipss.practicas.service;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.postgresql.util.PSQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;

import cl.ipss.practicas.exception.ReglaNegocioException;

/**
 * Convierte los errores de integridad de PostgreSQL en mensajes para el usuario.
 * Identifica la restricción por su nombre exacto: primero lo toma del campo
 * "constraint" que informa el servidor (PSQLException) y, como respaldo, lo
 * extrae del mensaje con un patrón anclado (no con una búsqueda de texto libre:
 * un valor escrito por el usuario podría contener el nombre de otra restricción).
 *
 * <p>Nunca se muestra ni se registra el texto técnico original, porque el
 * DETAIL del error de clave duplicada incluye el valor (RUT, correo) que chocó.
 * Al log solo van el SQLState (23505 unique, 23514 check, 23503 foreign key) y
 * el nombre de la restricción.</p>
 */
final class TraductorErroresBd {

	private static final Logger log = LoggerFactory.getLogger(TraductorErroresBd.class);

	private static final String MENSAJE_GENERICO = "No se pudo guardar: los datos no cumplen las reglas de la base de datos.";
	private static final String MENSAJE_PERSONA_DUPLICADA = "Ya existe una persona registrada con esos datos";
	private static final String MENSAJE_TELEFONO = "El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos).";

	/**
	 * Respaldo: 'duplicate key value violates unique constraint "x"', 'new row for relation "t" violates
	 * check constraint "x"' o '... violates foreign key constraint "x" on table ...'.
	 */
	private static final Pattern RESTRICCION = Pattern
			.compile("violates (?:unique|check|foreign key) constraint \"([a-z0-9_$]+)\"");

	/** Búsqueda por nombre exacto de la restricción. */
	private static final Map<String, String> MENSAJES = new HashMap<>();

	static {
		MENSAJES.put("uk_practica_estudiante",
				"El estudiante ya tiene una práctica en esa empresa con la misma fecha de inicio.");
		MENSAJES.put("fk_practica_jefe_empresa", "El jefe directo no pertenece a la empresa seleccionada.");
		// Mensaje genérico a propósito: no confirmar si un RUT o correo ya está registrado
		MENSAJES.put("uk_persona_rut", MENSAJE_PERSONA_DUPLICADA);
		MENSAJES.put("uk_persona_email", MENSAJE_PERSONA_DUPLICADA);
		MENSAJES.put("uk_empresa_rut", "Ya existe una empresa registrada con ese RUT.");
		MENSAJES.put("uk_usuario_username", "Ya existe un usuario con ese nombre.");
		MENSAJES.put("ck_practica_fechas", "La fecha de término debe ser posterior a la fecha de inicio.");
		MENSAJES.put("ck_practica_descripcion", "La descripción de actividades debe tener al menos 10 caracteres.");
		MENSAJES.put("ck_persona_telefono", MENSAJE_TELEFONO);
		MENSAJES.put("ck_empresa_telefono", MENSAJE_TELEFONO);
		MENSAJES.put("ck_persona_rut", "El RUT no tiene un formato válido.");
		MENSAJES.put("ck_persona_rut_oblig", "El RUT es obligatorio.");
		MENSAJES.put("ck_empresa_rut", "El RUT no tiene un formato válido.");
		MENSAJES.put("ck_empresa_sitio_web", "El sitio web debe comenzar con http:// o https://");
		MENSAJES.put("ck_persona_email", "El correo electrónico no es válido.");
		MENSAJES.put("ck_empresa_email", "El correo electrónico no es válido.");
		MENSAJES.put("fk_practica_estudiante", "El estudiante seleccionado no existe.");
		MENSAJES.put("fk_practica_empresa", "La empresa seleccionada no existe.");
		MENSAJES.put("fk_practica_profesor", "El profesor seleccionado no existe.");
	}

	private TraductorErroresBd() {
	}

	static ReglaNegocioException traducir(DataIntegrityViolationException e) {
		PSQLException pg = buscarPsql(e);
		String restriccion = extraerRestriccion(pg, NestedExceptionUtils.getMostSpecificCause(e).getMessage());
		// Solo SQLState y nombre de la restricción: el DETAIL de PostgreSQL trae el valor duplicado
		log.warn("Violación de integridad en la BD (SQLState={}, restricción={})", sqlState(e),
				restriccion == null ? "desconocida" : restriccion);
		String mensaje = restriccion == null ? null : MENSAJES.get(restriccion);
		return new ReglaNegocioException(mensaje != null ? mensaje : MENSAJE_GENERICO, e);
	}

	/** Nombre de la restricción: el que informa el servidor o, si falta, el del mensaje; null si no se reconoce. */
	private static String extraerRestriccion(PSQLException pg, String mensaje) {
		if (pg != null && pg.getServerErrorMessage() != null) {
			String nombre = pg.getServerErrorMessage().getConstraint();
			if (nombre != null && !nombre.isBlank()) {
				return nombre.toLowerCase(Locale.ROOT);
			}
		}
		return extraerRestriccion(mensaje);
	}

	/** Respaldo: devuelve el nombre de la restricción que nombra el mensaje de PostgreSQL, o null si no se reconoce. */
	static String extraerRestriccion(String mensaje) {
		if (mensaje == null) {
			return null;
		}
		Matcher m = RESTRICCION.matcher(mensaje.toLowerCase(Locale.ROOT));
		return m.find() ? m.group(1) : null;
	}

	/** Recorre la cadena de causas hasta el PSQLException, o null si no hay. */
	private static PSQLException buscarPsql(Throwable e) {
		for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
			if (t instanceof PSQLException pg) {
				return pg;
			}
		}
		return null;
	}

	private static String sqlState(Throwable e) {
		for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
			if (t instanceof SQLException sql && sql.getSQLState() != null) {
				return sql.getSQLState();
			}
		}
		return "desconocido";
	}
}
