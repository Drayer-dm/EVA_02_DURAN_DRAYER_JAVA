package cl.ipss.practicas.web;

import static cl.ipss.practicas.web.Paginas.contiene;
import static cl.ipss.practicas.web.Paginas.html;
import static cl.ipss.practicas.web.Paginas.noContiene;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.UncategorizedMongoDbException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.repository.mongo.BitacoraCambioRepository;
import cl.ipss.practicas.seguridad.ComoProfesor;

/**
 * Si MongoDB falla, el detalle de la práctica se muestra igual con el aviso "Historial no disponible".
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HistorialNoDisponibleTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private BitacoraCambioRepository bitacora;

	@Test
	@ComoProfesor(personaId = 4)
	void detalleSeMuestraConAvisoSiMongoFalla() throws Exception {
		when(bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Practica", 1L))
				.thenThrow(new UncategorizedMongoDbException("timeout con mongodb://usuario:clave@host", null));
		String pagina = html(mvc.perform(get("/practicas/1")).andExpect(status().isOk()));
		contiene(pagina, "Soluciones Digitales Andes SpA", "Historial de cambios", "Historial no disponible");
		noContiene(pagina, "mongodb://", "clave@host");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void muestraLaLineaDeTiempoConLosCamposCambiados() throws Exception {
		var cambio = new cl.ipss.practicas.model.document.BitacoraCambio();
		cambio.setEntidad("Practica");
		cambio.setEntidadId(1L);
		cambio.setOperacion(cl.ipss.practicas.model.enums.Operacion.ACTUALIZAR);
		cambio.setUsuario("patricia.morales");
		cambio.setFecha(java.time.Instant.parse("2026-12-09T13:42:00Z")); // 10:42 en Chile (UTC-3 en verano)
		cambio.setDatosAnteriores(java.util.Map.of("estado", "EN_CURSO", "observaciones", "a"));
		cambio.setDatosNuevos(java.util.Map.of("estado", "FINALIZADA", "observaciones", "a"));
		when(bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Practica", 1L)).thenReturn(java.util.List.of(cambio));

		String pagina = html(mvc.perform(get("/practicas/1")).andExpect(status().isOk()));
		contiene(pagina, "Actualizada", "por patricia.morales", "09-12-2026 10:42", "Cambió: Estado");
		noContiene(pagina, "Historial no disponible", "FINALIZADA");
	}
}
