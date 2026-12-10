package cl.ipss.practicas.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.model.entity.Persona;
import cl.ipss.practicas.model.entity.Profesor;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/**
 * El correo debe cumplir lo mismo que el CHECK de la BD (un punto después de
 * la @). Así el error se muestra en el formulario y no llega a PostgreSQL.
 */
class EmailValidacionTest {

	private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

	@ParameterizedTest(name = "persona: {0} -> {1} error(es)")
	@CsvSource({
			"ana.rojas@colegio.example.com, 0",
			"a@b.cl, 0",
			"a@b, 1",
			"sin-arroba.cl, 1"
	})
	void validaCorreoDePersona(String correo, int erroresEsperados) {
		Persona persona = new Profesor();
		persona.setEmail(correo);
		assertEquals(erroresEsperados, validador.validateProperty(persona, "email").size());
	}

	@ParameterizedTest(name = "empresa: {0} -> {1} error(es)")
	@CsvSource({
			"contacto@andes.example.com, 0",
			"rrhh@empresa, 1"
	})
	void validaCorreoDeEmpresa(String correo, int erroresEsperados) {
		Empresa empresa = new Empresa();
		empresa.setEmail(correo);
		assertEquals(erroresEsperados, validador.validateProperty(empresa, "email").size());
	}
}
