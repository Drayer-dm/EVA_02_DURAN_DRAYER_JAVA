package cl.ipss.practicas.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.springframework.test.web.servlet.ResultActions;

/**
 * Ayudas de las pruebas de vistas: leer el HTML de la respuesta y comprobar si contiene un texto.
 */
final class Paginas {

	private Paginas() {
	}

	static String html(ResultActions resultado) throws Exception {
		return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	static void contiene(String html, String... textos) {
		for (String texto : textos) {
			assertTrue(html.contains(texto), "Debería contener: " + texto);
		}
	}

	static void noContiene(String html, String... textos) {
		for (String texto : textos) {
			assertFalse(html.contains(texto), "No debería contener: " + texto);
		}
	}
}
