package cl.ipss.practicas.web;

import static cl.ipss.practicas.web.Paginas.contiene;
import static cl.ipss.practicas.web.Paginas.html;
import static cl.ipss.practicas.web.Paginas.noContiene;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import cl.ipss.practicas.seguridad.ComoEstudiante;

/**
 * Páginas de error y cabeceras de seguridad de las vistas. Ninguna muestra la
 * página "Whitelabel" ni textos técnicos.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ErroresVistasTest {

	@Autowired
	private MockMvc mvc;

	@Test
	@ComoEstudiante(personaId = 1)
	void estadoInvalidoDaLaPagina400() throws Exception {
		String pagina = html(mvc.perform(get("/practicas").param("estado", "XYZ")).andExpect(status().isBadRequest()));
		contiene(pagina, "No pudimos procesar la solicitud", "Volver a Mis prácticas");
		noContiene(pagina, "Whitelabel", "XYZ", "MethodArgumentTypeMismatch", "cl.ipss");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void idQueNoEsNumeroDaLaPagina400() throws Exception {
		contiene(html(mvc.perform(get("/practicas/abc")).andExpect(status().isBadRequest())),
				"No pudimos procesar la solicitud");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void urlInexistenteDaLaPagina404() throws Exception {
		String pagina = html(mvc.perform(get("/esta-ruta-no-existe")).andExpect(status().isNotFound()));
		contiene(pagina, "No encontramos lo que buscas", "Volver a Mis prácticas");
		noContiene(pagina, "Whitelabel");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void lasPaginasDeLaAplicacionLlevanContentSecurityPolicy() throws Exception {
		for (String ruta : new String[] { "/practicas", "/practicas/nueva", "/practicas/1", "/perfil", "/empresas",
				"/empresas/nueva", "/empresas/1", "/esta-ruta-no-existe" }) {
			MvcResult resultado = mvc.perform(get(ruta)).andReturn();
			String csp = resultado.getResponse().getHeader("Content-Security-Policy");
			assertNotNull(csp, "Falta la CSP en " + ruta);
			assertTrue(csp.contains("script-src 'self'") && csp.contains("style-src 'self'"), ruta);
			// Sin estilos ni scripts en línea (la CSP los bloquearía)
			String html = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
			noContiene(html, " style=\"", "<style", "<script", "onclick=");
		}
	}

	@Test
	void sinSesionLaPaginaDeErrorEsLaPublicaConEnlaceAlLogin() throws Exception {
		// Así llega un error fuera de MVC: Spring Boot reenvía a /error con el código
		String pagina = html(mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr("jakarta.servlet.error.status_code", 404))
				.andExpect(status().isNotFound()));
		contiene(pagina, "No encontramos lo que buscas", "Ir a iniciar sesión");
		noContiene(pagina, "Whitelabel", "Cerrar sesión", "menu-lateral");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void conSesionLaPaginaDeErrorFueraDeMvcUsaLaPlantillaDeLaAplicacion() throws Exception {
		String pagina = html(mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr("jakarta.servlet.error.status_code", 403))
				.andExpect(status().isForbidden()));
		contiene(pagina, "No tienes permiso para esto", "menu-lateral", "Volver a Mis prácticas");
	}
}
