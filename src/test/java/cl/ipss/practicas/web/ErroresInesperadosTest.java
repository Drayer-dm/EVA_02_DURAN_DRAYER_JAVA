package cl.ipss.practicas.web;

import static cl.ipss.practicas.web.Paginas.contiene;
import static cl.ipss.practicas.web.Paginas.html;
import static cl.ipss.practicas.web.Paginas.noContiene;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.service.PracticaService;

/**
 * Errores que el usuario no debería ver nunca: el servicio se reemplaza por uno que falla
 * y se comprueba que la página no filtra el mensaje de la excepción.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ErroresInesperadosTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private PracticaService practicas;

	@Test
	@ComoEstudiante(personaId = 1)
	void errorInesperadoDaLa500SinFiltrarElMensaje() throws Exception {
		when(practicas.listar(any())).thenThrow(
				new IllegalStateException("could not execute statement [Duplicate entry 'secreto@x.cl'] crear.form.campo"));
		String pagina = html(mvc.perform(get("/practicas")).andExpect(status().isInternalServerError()));
		contiene(pagina, "Algo salió mal de nuestro lado", "Volver a Mis prácticas");
		noContiene(pagina, "secreto@x.cl", "crear.form.campo", "IllegalStateException", "Whitelabel", "Exception");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void conflictoQueNoAtrapaNingunControladorDaLa409() throws Exception {
		when(practicas.obtener(any())).thenThrow(new ConflictoEdicionException("mensaje interno"));
		String pagina = html(mvc.perform(get("/practicas/1")).andExpect(status().isConflict()));
		contiene(pagina, "Alguien más cambió este registro");
		noContiene(pagina, "mensaje interno");
	}
}
