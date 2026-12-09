package cl.ipss.practicas.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Comprueba la cadena de filtros: exige login, mantiene CSRF y envía las cabeceras de seguridad.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadWebTest {

	@Autowired
	private MockMvc mvc;

	@Test
	void sinSesionRedirigeAlLogin() throws Exception {
		mvc.perform(get("/practicas")).andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void laPaginaDeLoginEsPublica() throws Exception {
		mvc.perform(get("/login")).andExpect(status().isOk());
	}

	@Test
	void elLoginSinTokenCsrfEsRechazado() throws Exception {
		mvc.perform(post("/login").param("username", "x").param("password", "y"))
				.andExpect(status().isForbidden());
	}

	@Test
	void elLogoutSoloFuncionaPorPostConTokenCsrf() throws Exception {
		mvc.perform(post("/logout").with(user("alguien").roles("ESTUDIANTE")))
				.andExpect(status().isForbidden());
		mvc.perform(post("/logout").with(user("alguien").roles("ESTUDIANTE")).with(csrf()))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?logout"));
	}

	@Test
	void enviaLasCabecerasDeSeguridad() throws Exception {
		mvc.perform(get("/login")).andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string("Referrer-Policy", "same-origin"));
	}
}
