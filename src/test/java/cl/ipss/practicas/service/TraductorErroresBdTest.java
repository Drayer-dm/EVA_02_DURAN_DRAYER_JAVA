package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cl.ipss.practicas.exception.ReglaNegocioException;

/**
 * La restricción se identifica por su nombre exacto, no por texto contenido en el mensaje.
 */
class TraductorErroresBdTest {

	/** Error tal como lo informa el servidor PostgreSQL: SQLState, mensaje y nombre de la restricción. */
	private static DataIntegrityViolationException errorPg(String sqlState, String mensaje, String restriccion) {
		String campos = "SERROR\0C" + sqlState + "\0M" + mensaje + "\0D" + "Key (rut)=(valor-secreto) ya existe."
				+ (restriccion == null ? "" : "\0n" + restriccion) + "\0";
		return new DataIntegrityViolationException("violación de integridad",
				new PSQLException(new ServerErrorMessage(campos)));
	}

	/** Error sin el campo constraint (solo el texto del mensaje): ejercita el respaldo. */
	private static DataIntegrityViolationException error(String mensaje) {
		return new DataIntegrityViolationException("violación de integridad", new SQLException(mensaje, "23505"));
	}

	private static DataIntegrityViolationException check(String restriccion) {
		return errorPg("23514", "new row for relation \"x\" violates check constraint \"" + restriccion + "\"",
				restriccion);
	}

	private static String mensajeCheck(String restriccion) {
		return "new row for relation \"x\" violates check constraint \"" + restriccion + "\"";
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			ck_persona_rut | El RUT no tiene un formato válido.
			ck_persona_rut_oblig | El RUT es obligatorio.
			ck_empresa_rut | El RUT no tiene un formato válido.
			ck_empresa_sitio_web | El sitio web debe comenzar con http:// o https://
			ck_persona_telefono | El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos).
			ck_empresa_telefono | El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos).
			ck_persona_email | El correo electrónico no es válido.
			ck_empresa_email | El correo electrónico no es válido.
			ck_practica_fechas | La fecha de término debe ser posterior a la fecha de inicio.
			ck_practica_descripcion | La descripción de actividades debe tener al menos 10 caracteres.
			""")
	void cadaRestriccionCheckTieneSuMensaje(String restriccion, String esperado) {
		assertEquals(esperado, TraductorErroresBd.traducir(check(restriccion)).getMessage());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			uk_persona_rut | Ya existe una persona registrada con esos datos
			uk_persona_email | Ya existe una persona registrada con esos datos
			uk_empresa_rut | Ya existe una empresa registrada con ese RUT.
			uk_usuario_username | Ya existe un usuario con ese nombre.
			uk_practica_estudiante | El estudiante ya tiene una práctica en esa empresa con la misma fecha de inicio.
			""")
	void cadaRestriccionUnicaTieneSuMensaje(String clave, String esperado) {
		ReglaNegocioException e = TraductorErroresBd.traducir(errorPg("23505",
				"duplicate key value violates unique constraint \"" + clave + "\"", clave));
		assertEquals(esperado, e.getMessage());
		assertFalse(e.getMessage().contains("valor-secreto"));
	}

	@Test
	void claveForaneaSeIdentificaPorSuNombre() {
		String mensaje = "insert or update on table \"practica\" violates foreign key constraint \"fk_practica_jefe_empresa\"";
		assertEquals("El jefe directo no pertenece a la empresa seleccionada.",
				TraductorErroresBd.traducir(errorPg("23503", mensaje, "fk_practica_jefe_empresa")).getMessage());
	}

	@Test
	void sinCampoConstraintUsaElRespaldoDelMensaje() {
		assertEquals("El RUT es obligatorio.",
				TraductorErroresBd.traducir(error(mensajeCheck("ck_persona_rut_oblig"))).getMessage());
		assertEquals("uk_persona_email", TraductorErroresBd
				.extraerRestriccion("duplicate key value violates unique constraint \"uk_persona_email\""));
		assertEquals("fk_practica_empresa", TraductorErroresBd.extraerRestriccion(
				"insert or update on table \"practica\" violates foreign key constraint \"fk_practica_empresa\" on table x"));
	}

	@Test
	void psqlEnLaCadenaDeCausasSeEncuentra() {
		PSQLException pg = new PSQLException(new ServerErrorMessage(
				"SERROR\0C23505\0Mduplicate key\0nuk_empresa_rut\0"));
		DataIntegrityViolationException e = new DataIntegrityViolationException("x",
				new RuntimeException("envoltorio", new RuntimeException("otro", pg)));
		assertEquals("Ya existe una empresa registrada con ese RUT.", TraductorErroresBd.traducir(e).getMessage());
	}

	@Test
	void rutObligatorioNoSeConfundeConFormatoDeRut() {
		String oblig = TraductorErroresBd.traducir(check("ck_persona_rut_oblig")).getMessage();
		String formato = TraductorErroresBd.traducir(check("ck_persona_rut")).getMessage();
		assertEquals("El RUT es obligatorio.", oblig);
		assertEquals("El RUT no tiene un formato válido.", formato);
	}

	@Test
	void unValorQueMencionaOtraRestriccionNoEngaña() {
		// El campo n manda sobre cualquier texto del mensaje
		String mensaje = "duplicate key value violates unique constraint \"ck_persona_rut\"";
		assertEquals("Ya existe una persona registrada con esos datos",
				TraductorErroresBd.traducir(errorPg("23505", mensaje, "uk_persona_email")).getMessage());
		// Un texto cualquiera que mencione una restricción, sin la frase anclada, no se reconoce
		assertNull(TraductorErroresBd.extraerRestriccion("valor 'constraint \"uk_persona_email\"' inválido"));
	}

	@Test
	void restriccionDesconocidaOMensajeSinNombreDaElMensajeGenerico() {
		String generico = "No se pudo guardar: los datos no cumplen las reglas de la base de datos.";
		assertEquals(generico, TraductorErroresBd.traducir(check("ck_inventada")).getMessage());
		assertEquals(generico, TraductorErroresBd.traducir(error("value too long for type character varying(5)")).getMessage());
		assertEquals(generico,
				TraductorErroresBd.traducir(new DataIntegrityViolationException("sin causa")).getMessage());
		assertNull(TraductorErroresBd.extraerRestriccion(null));
	}

	@Test
	void conservaLaCausaOriginal() {
		DataIntegrityViolationException original = check("ck_persona_rut");
		assertSame(original, TraductorErroresBd.traducir(original).getCause());
	}

	@Test
	void elWarnSoloTraeSqlStateYRestriccion() {
		Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(TraductorErroresBd.class);
		ListAppender<ILoggingEvent> anexo = new ListAppender<>();
		anexo.start();
		logger.addAppender(anexo);
		try {
			TraductorErroresBd.traducir(errorPg("23505",
					"duplicate key value violates unique constraint \"uk_persona_rut\"", "uk_persona_rut"));
		} finally {
			logger.detachAppender(anexo);
		}
		List<ILoggingEvent> eventos = anexo.list;
		assertEquals(1, eventos.size());
		String texto = eventos.get(0).getFormattedMessage();
		assertTrue(texto.contains("23505"));
		assertTrue(texto.contains("uk_persona_rut"));
		assertFalse(texto.contains("valor-secreto"));
		assertNull(eventos.get(0).getThrowableProxy());
	}
}
