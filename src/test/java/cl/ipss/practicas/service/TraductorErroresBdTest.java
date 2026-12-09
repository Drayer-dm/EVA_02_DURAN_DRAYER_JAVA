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
import org.springframework.dao.DataIntegrityViolationException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import cl.ipss.practicas.exception.ReglaNegocioException;

/**
 * La restricción se identifica por su nombre exacto, no por texto contenido en el mensaje.
 */
class TraductorErroresBdTest {

	private static DataIntegrityViolationException error(String mensajeMysql) {
		return new DataIntegrityViolationException("violación de integridad",
				new SQLException(mensajeMysql, "23000", 3819));
	}

	private static String check(String restriccion) {
		return "Check constraint '" + restriccion + "' is violated.";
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
		assertEquals(esperado, TraductorErroresBd.traducir(error(check(restriccion))).getMessage());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			persona.uk_persona_rut | Ya existe una persona registrada con esos datos
			persona.uk_persona_email | Ya existe una persona registrada con esos datos
			empresa.uk_empresa_rut | Ya existe una empresa registrada con ese RUT.
			usuario.uk_usuario_username | Ya existe un usuario con ese nombre.
			practica.uk_practica_estudiante | El estudiante ya tiene una práctica en esa empresa con la misma fecha de inicio.
			""")
	void cadaRestriccionUnicaTieneSuMensaje(String clave, String esperado) {
		ReglaNegocioException e = TraductorErroresBd
				.traducir(error("Duplicate entry 'valor-secreto' for key '" + clave + "'"));
		assertEquals(esperado, e.getMessage());
		assertFalse(e.getMessage().contains("valor-secreto"));
	}

	@Test
	void claveForaneaSeIdentificaPorSuNombre() {
		String mensaje = "Cannot add or update a child row: a foreign key constraint fails "
				+ "(`practicas_db`.`practica`, CONSTRAINT `fk_practica_jefe_empresa` FOREIGN KEY (`jefe_directo_id`, "
				+ "`empresa_id`) REFERENCES `jefe_directo` (`id`, `empresa_id`))";
		assertEquals("El jefe directo no pertenece a la empresa seleccionada.",
				TraductorErroresBd.traducir(error(mensaje)).getMessage());
	}

	@Test
	void rutObligatorioNoSeConfundeConFormatoDeRut() {
		String oblig = TraductorErroresBd.traducir(error(check("ck_persona_rut_oblig"))).getMessage();
		String formato = TraductorErroresBd.traducir(error(check("ck_persona_rut"))).getMessage();
		assertEquals("El RUT es obligatorio.", oblig);
		assertEquals("El RUT no tiene un formato válido.", formato);
	}

	@Test
	void unValorQueMencionaOtraRestriccionNoEngaña() {
		String mensaje = "Duplicate entry 'ck_persona_rut' for key 'persona.uk_persona_email'";
		assertEquals("Ya existe una persona registrada con esos datos",
				TraductorErroresBd.traducir(error(mensaje)).getMessage());
		assertEquals("uk_persona_email", TraductorErroresBd.extraerRestriccion(mensaje));
	}

	@Test
	void restriccionDesconocidaOMensajeSinNombreDaElMensajeGenerico() {
		String generico = "No se pudo guardar: los datos no cumplen las reglas de la base de datos.";
		assertEquals(generico, TraductorErroresBd.traducir(error(check("ck_inventada"))).getMessage());
		assertEquals(generico, TraductorErroresBd.traducir(error("Data too long for column 'x' at row 1")).getMessage());
		assertEquals(generico,
				TraductorErroresBd.traducir(new DataIntegrityViolationException("sin causa")).getMessage());
		assertNull(TraductorErroresBd.extraerRestriccion(null));
	}

	@Test
	void conservaLaCausaOriginal() {
		DataIntegrityViolationException original = error(check("ck_persona_rut"));
		assertSame(original, TraductorErroresBd.traducir(original).getCause());
	}

	@Test
	void elWarnSoloTraeSqlStateYRestriccion() {
		Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(TraductorErroresBd.class);
		ListAppender<ILoggingEvent> anexo = new ListAppender<>();
		anexo.start();
		logger.addAppender(anexo);
		try {
			TraductorErroresBd.traducir(error("Duplicate entry 'valor-secreto' for key 'persona.uk_persona_rut'"));
		} finally {
			logger.detachAppender(anexo);
		}
		List<ILoggingEvent> eventos = anexo.list;
		assertEquals(1, eventos.size());
		String texto = eventos.get(0).getFormattedMessage();
		assertTrue(texto.contains("23000"));
		assertTrue(texto.contains("uk_persona_rut"));
		assertFalse(texto.contains("valor-secreto"));
		assertNull(eventos.get(0).getThrowableProxy());
	}
}
