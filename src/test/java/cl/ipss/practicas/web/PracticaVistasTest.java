package cl.ipss.practicas.web;

import static cl.ipss.practicas.web.Paginas.contiene;
import static cl.ipss.practicas.web.Paginas.html;
import static cl.ipss.practicas.web.Paginas.noContiene;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.repository.PracticaRepository;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.seguridad.ComoProfesor;

/**
 * Pantallas de prácticas (lista, detalle, crear, editar y eliminar) contra la BD de pruebas.
 * Cada prueba se deshace al terminar. Datos de prueba: estudiante 1 con la práctica 1,
 * estudiante 2 con la 2 y estudiante 3 con la 3; profesor 4.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PracticaVistasTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private PracticaRepository repositorio;

	/** Formulario válido de crear para el estudiante 1 (empresa 2 con su jefe 7, sin cruzarse con su práctica). */
	private MockHttpServletRequestBuilder crearConDatosValidos(String... cambios) {
		Map<String, String> datos = new LinkedHashMap<>();
		datos.put("empresaId", "2");
		datos.put("jefeDirectoId", "7");
		datos.put("profesorId", "4");
		datos.put("fechaInicio", "2028-01-10");
		datos.put("fechaTermino", "2028-04-10");
		datos.put("descripcionActividades", "Apoyo en instalaciones eléctricas y lectura de planos.");
		// Pares clave, valor que reemplazan o agregan campos
		for (int i = 0; i < cambios.length; i += 2) {
			datos.put(cambios[i], cambios[i + 1]);
		}
		MockHttpServletRequestBuilder peticion = post("/practicas").with(csrf());
		datos.forEach(peticion::param);
		return peticion;
	}

	/** Formulario de editar la práctica 2 (estudiante 2) con la versión indicada. */
	private MockHttpServletRequestBuilder editarPractica2(long version) {
		return post("/practicas/2").with(csrf())
				.param("estudianteId", "2").param("estado", "EN_CURSO")
				.param("empresaId", "2").param("jefeDirectoId", "7").param("profesorId", "5")
				.param("fechaInicio", "2026-10-05").param("fechaTermino", "2027-01-29")
				.param("descripcionActividades", "Apoyo en instalaciones eléctricas domiciliarias.")
				.param("observaciones", "Nota nueva del profesor")
				.param("version", String.valueOf(version));
	}

	// ------------------------------------------------------------------ Lista y detalle

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteVeSoloSusPracticasEnLaLista() throws Exception {
		MvcResult resultado = mvc.perform(get("/practicas")).andExpect(status().isOk()).andReturn();
		String csp = resultado.getResponse().getHeader("Content-Security-Policy");
		assertTrue(csp != null && csp.contains("default-src 'self'") && csp.contains("script-src 'self'"));
		String pagina = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
		contiene(pagina, "Soluciones Digitales Andes SpA", "Mis prácticas");
		noContiene(pagina, "Electro Servicios del Sur", "Automotriz Cordillera");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteVeElDetalleDeSuPractica() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/1")).andExpect(status().isOk()));
		contiene(pagina, "Soluciones Digitales Andes SpA", "Valentina Andrea Soto Muñoz", "Técnico en Programación",
				"Andrés Felipe Salinas Rojas", "Patricia Elena Morales Vega", "03-08-2026", "27-11-2026",
				"Duración", "Registrada por", "Volver a prácticas", "https://andes.example.com",
				"rel=\"noopener noreferrer\"", "target=\"_blank\"");
		// Las acciones y el historial son solo del profesor
		noContiene(pagina, "Historial de cambios", "/practicas/1/editar", "/practicas/1/eliminar");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoVeLaPracticaAjenaYRecibeLaPagina404() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/2")).andExpect(status().isNotFound()));
		contiene(pagina, "No encontramos lo que buscas");
		noContiene(pagina, "Electro Servicios");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorVeElDetalleConAccionesEHistorial() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/1")).andExpect(status().isOk()));
		contiene(pagina, "Historial de cambios", "/practicas/1/editar", "/practicas/1/eliminar", "Editar", "Eliminar");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void practicaInexistenteDaLaMismaPagina404() throws Exception {
		String inexistente = html(mvc.perform(get("/practicas/999999")).andExpect(status().isNotFound()));
		contiene(inexistente, "No encontramos lo que buscas");
	}

	// ------------------------------------------------------------------ Crear

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteVeElFormularioDeCrearSinCamposDelProfesor() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/nueva")).andExpect(status().isOk()));
		contiene(pagina, "Nueva práctica", "Empresa", "Jefe directo", "Profesor supervisor", "Fecha de inicio",
				"Mínimo 10 caracteres", "<optgroup label=\"Electro Servicios del Sur Ltda.\">",
				"¿No está la empresa? Regístrala", "/empresas/nueva", "type=\"date\"");
		noContiene(pagina, "id=\"estudianteId\"", "id=\"estado\"", "id=\"observaciones\"");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorVeElFormularioConEstudianteEstadoYObservaciones() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/nueva")).andExpect(status().isOk()));
		contiene(pagina, "id=\"estudianteId\"", "id=\"estado\"", "id=\"observaciones\"",
				"Valentina Andrea Soto Muñoz · Técnico en Programación", "Planificada");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void losCombosNoTraenDatosPersonales() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/nueva")).andExpect(status().isOk()));
		// Hay nombres (lo que el profesor necesita para elegir)...
		contiene(pagina, "Patricia Elena Morales Vega", "Rodrigo Esteban Contreras Díaz", "Carolina Paz Vidal Toro");
		// ...pero ni RUT ni correo ni teléfono de profesores, jefes ni estudiantes
		noContiene(pagina, "12456789-0", "13987654-7", "15234567-4", "21345678-4", "example.com",
				"+56 9 5432 1098", "+56 9 8765 4321");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteCreaLaPracticaAsuNombreAunqueEnvieOtroEstudiante() throws Exception {
		MvcResult resultado = mvc.perform(crearConDatosValidos("estudianteId", "2", "estado", "FINALIZADA",
				"observaciones", "Intento de colarla"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/practicas/*"))
				.andExpect(flash().attribute("mensajeExito", "Práctica registrada correctamente."))
				.andReturn();
		String url = resultado.getResponse().getRedirectedUrl();
		long id = Long.parseLong(url.substring(url.lastIndexOf('/') + 1));

		Practica creada = repositorio.findById(id).orElseThrow();
		assertEquals(1L, creada.getEstudiante().getId());
		assertEquals(EstadoPractica.PLANIFICADA, creada.getEstado());
		assertNull(creada.getObservaciones());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void formularioConErroresVuelveConMensajesYCombosCargados() throws Exception {
		MvcResult resultado = mvc.perform(post("/practicas").with(csrf())
				.param("descripcionActividades", "corta"))
				.andExpect(status().isOk()).andReturn();
		String pagina = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
		contiene(pagina, "La empresa es obligatoria", "El jefe directo es obligatorio",
				"El profesor supervisor es obligatorio", "La fecha de inicio es obligatoria",
				"La descripción debe tener entre 10 y 2000 caracteres",
				// Los combos siguen cargados
				"Electro Servicios del Sur Ltda.", "Patricia Elena Morales Vega");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void fechaConFormatoInvalidoMuestraUnMensajeEnEspanol() throws Exception {
		String pagina = html(mvc.perform(crearConDatosValidos("fechaInicio", "no-es-fecha"))
				.andExpect(status().isOk()));
		contiene(pagina, "La fecha no es válida");
		noContiene(pagina, "Failed to convert", "java.time");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void jefeDeOtraEmpresaMuestraLaAlertaDeReglaNegocio() throws Exception {
		// Empresa 1 con el jefe 7, que trabaja en la empresa 2
		String pagina = html(mvc.perform(crearConDatosValidos("empresaId", "1"))
				.andExpect(status().isOk()));
		contiene(pagina, "El jefe directo seleccionado no pertenece a la empresa elegida.", "role=\"alert\"");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorDebeElegirEstudianteYEstado() throws Exception {
		String pagina = html(mvc.perform(crearConDatosValidos()).andExpect(status().isOk()));
		contiene(pagina, "El estudiante es obligatorio", "El estado es obligatorio");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorCreaParaUnEstudianteConEstadoYObservaciones() throws Exception {
		MvcResult resultado = mvc.perform(crearConDatosValidos("estudianteId", "1", "estado", "EN_CURSO",
				"observaciones", "Nota del profesor"))
				.andExpect(status().is3xxRedirection()).andReturn();
		String url = resultado.getResponse().getRedirectedUrl();
		Practica creada = repositorio.findById(Long.parseLong(url.substring(url.lastIndexOf('/') + 1))).orElseThrow();
		assertEquals(EstadoPractica.EN_CURSO, creada.getEstado());
		assertEquals("Nota del profesor", creada.getObservaciones());
	}

	@Test
	void sinCsrfElPostEsRechazado() throws Exception {
		mvc.perform(post("/practicas").with(user("x").roles("ESTUDIANTE"))).andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ Editar

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoPuedeVerNiEnviarLaEdicion() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/1/editar")).andExpect(status().isForbidden()));
		contiene(pagina, "No tienes permiso para esto");
		mvc.perform(editarPractica2(0)).andExpect(status().isForbidden());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorVeElFormularioDeEdicionConLosDatosYLaVersion() throws Exception {
		String pagina = html(mvc.perform(get("/practicas/2/editar")).andExpect(status().isOk()));
		contiene(pagina, "Editar práctica", "value=\"2026-10-05\"", "value=\"2027-01-29\"", "name=\"version\"",
				"type=\"hidden\"", "Guardar cambios", "action=\"/practicas/2\"");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorEditaLaPractica() throws Exception {
		long version = repositorio.findById(2L).orElseThrow().getVersion();
		mvc.perform(editarPractica2(version))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/practicas/2"))
				.andExpect(flash().attribute("mensajeExito", "Cambios guardados."));
		assertEquals("Nota nueva del profesor", repositorio.findById(2L).orElseThrow().getObservaciones());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void versionDesactualizadaMuestraElAvisoDeConflicto() throws Exception {
		long version = repositorio.findById(2L).orElseThrow().getVersion();
		String pagina = html(mvc.perform(editarPractica2(version + 5)).andExpect(status().isOk()));
		contiene(pagina, "modificada por otra persona", "Recargar la práctica", "/practicas/2/editar");
		// No se guardó nada
		assertNull(repositorio.findById(2L).orElseThrow().getObservaciones());
	}

	// ------------------------------------------------------------------ Eliminar

	@Test
	@ComoProfesor(personaId = 4)
	void profesorVeLaConfirmacionYElimina() throws Exception {
		long version = repositorio.findById(3L).orElseThrow().getVersion();
		String pagina = html(mvc.perform(get("/practicas/3/eliminar")).andExpect(status().isOk()));
		contiene(pagina, "Esta acción no se puede deshacer", "Eliminar definitivamente", "Cancelar",
				"name=\"version\"", "Automotriz Cordillera S.A.");

		mvc.perform(post("/practicas/3/eliminar").with(csrf()).param("version", String.valueOf(version)))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/practicas"))
				.andExpect(flash().attribute("mensajeExito", "Práctica eliminada."));
		assertFalse(repositorio.existsById(3L));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void eliminarConVersionDesactualizadaNoBorraYAvisa() throws Exception {
		long version = repositorio.findById(3L).orElseThrow().getVersion();
		mvc.perform(post("/practicas/3/eliminar").with(csrf()).param("version", String.valueOf(version + 9)))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/practicas/3/eliminar"))
				.andExpect(flash().attributeExists("mensajeError"));
		assertTrue(repositorio.existsById(3L));
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoPuedeEliminar() throws Exception {
		mvc.perform(get("/practicas/1/eliminar")).andExpect(status().isForbidden());
		mvc.perform(post("/practicas/1/eliminar").with(csrf()).param("version", "0"))
				.andExpect(status().isForbidden());
		assertTrue(repositorio.existsById(1L));
	}
}
