package cl.ipss.practicas.web;

import static cl.ipss.practicas.web.Paginas.contiene;
import static cl.ipss.practicas.web.Paginas.html;
import static cl.ipss.practicas.web.Paginas.noContiene;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.repository.JefeDirectoRepository;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.seguridad.ComoProfesor;

/**
 * Pantallas de "Mi perfil" (solo estudiante) y de empresas (los dos roles).
 * Cada prueba se deshace al terminar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PerfilYEmpresasVistasTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JefeDirectoRepository jefes;

	private MockHttpServletRequestBuilder crearEmpresa(String sitioWeb, String rut) {
		return post("/empresas").with(csrf())
				.param("rut", rut).param("razonSocial", "Empresa de Prueba SpA")
				.param("direccion", "Calle Falsa 123").param("comuna", "Santiago")
				.param("telefono", "+56 2 2222 3333").param("sitioWeb", sitioWeb);
	}

	// ------------------------------------------------------------------ Perfil

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteVeSuPerfil() throws Exception {
		String pagina = html(mvc.perform(get("/perfil")).andExpect(status().isOk()));
		contiene(pagina, "Mi perfil", "Valentina Andrea Soto Muñoz", "21345678-4",
				"valentina.soto@alumnos.example.com", "Técnico en Programación", "15-04-2007", "2025",
				"value=\"+56 9 8765 4321\"", "Pasaje Las Lilas 321, Puente Alto");
		// Es solo suyo: nada de otros estudiantes
		noContiene(pagina, "Matías", "21876543-2");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteActualizaSusDatos() throws Exception {
		mvc.perform(post("/perfil").with(csrf()).param("telefono", "+56 9 1111 2222").param("direccion", "Calle Nueva 456"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/perfil"))
				.andExpect(flash().attribute("mensajeExito", "Tus datos se actualizaron."));
		String pagina = html(mvc.perform(get("/perfil")).andExpect(status().isOk()));
		contiene(pagina, "+56 9 1111 2222", "Calle Nueva 456");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void telefonoInvalidoVuelveConElError() throws Exception {
		String pagina = html(mvc.perform(post("/perfil").with(csrf()).param("telefono", "abc").param("direccion", "x"))
				.andExpect(status().isOk()));
		contiene(pagina, "El teléfono debe tener entre 8 y 16 dígitos", "Valentina Andrea Soto Muñoz");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorNoPuedeUsarElPerfil() throws Exception {
		mvc.perform(get("/perfil")).andExpect(status().isForbidden());
		mvc.perform(post("/perfil").with(csrf()).param("telefono", "+56 9 1111 2222"))
				.andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ Empresas

	@Test
	@ComoEstudiante(personaId = 1)
	void ambosRolesVenLaListaDeEmpresas() throws Exception {
		String pagina = html(mvc.perform(get("/empresas")).andExpect(status().isOk()));
		contiene(pagina, "Soluciones Digitales Andes SpA", "Electro Servicios del Sur Ltda.", "Providencia",
				"Registrar empresa", "Jefes directos");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorTambienVeLasEmpresas() throws Exception {
		contiene(html(mvc.perform(get("/empresas")).andExpect(status().isOk())), "Automotriz Cordillera S.A.");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteRegistraUnaEmpresa() throws Exception {
		mvc.perform(crearEmpresa("https://prueba.example.com", "10.000.013-K"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("/empresas/*"))
				.andExpect(flash().attribute("mensajeExito", "Empresa registrada correctamente."));
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void sitioWebConJavascriptMuestraElErrorDelCampo() throws Exception {
		String pagina = html(mvc.perform(crearEmpresa("javascript:alert(1)", "10.000.013-K"))
				.andExpect(status().isOk()));
		contiene(pagina, "El sitio web debe comenzar con http:// o https://", "aria-invalid=\"true\"");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void rutRepetidoMuestraLaAlertaDeReglaNegocio() throws Exception {
		String pagina = html(mvc.perform(crearEmpresa("https://prueba.example.com", "76123456-0"))
				.andExpect(status().isOk()));
		contiene(pagina, "Ya existe una empresa registrada con ese RUT.", "role=\"alert\"");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void detalleDeEmpresaMuestraSusJefesYUnEnlaceExternoSeguro() throws Exception {
		String pagina = html(mvc.perform(get("/empresas/1")).andExpect(status().isOk()));
		contiene(pagina, "Soluciones Digitales Andes SpA", "Andrés Felipe Salinas Rojas", "Líder de Desarrollo",
				"Agregar un jefe directo",
				"href=\"https://andes.example.com\"", "target=\"_blank\"", "rel=\"noopener noreferrer\"");
		noContiene(pagina, "Carolina Paz Vidal"); // jefe de otra empresa
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoVeElContactoDeLosJefesEnElDetalleDeEmpresa() throws Exception {
		String pagina = html(mvc.perform(get("/empresas/1")).andExpect(status().isOk()));
		contiene(pagina, "Andrés Felipe Salinas Rojas", "Líder de Desarrollo");
		noContiene(pagina, "andres.salinas@andes.example.com");
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorVeElContactoDeLosJefesEnElDetalleDeEmpresa() throws Exception {
		String pagina = html(mvc.perform(get("/empresas/1")).andExpect(status().isOk()));
		contiene(pagina, "Andrés Felipe Salinas Rojas", "andres.salinas@andes.example.com");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void empresaInexistenteDaLaPagina404() throws Exception {
		contiene(html(mvc.perform(get("/empresas/999999")).andExpect(status().isNotFound())),
				"No encontramos lo que buscas");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void agregaUnJefeDirectoALaEmpresaDeLaUrlAunqueElFormularioDigaOtra() throws Exception {
		int antesEmpresa1 = jefes.findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(1L).size();
		int antesEmpresa2 = jefes.findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(2L).size();
		mvc.perform(post("/empresas/1/jefes").with(csrf())
				.param("empresaId", "2") // se ignora: manda la URL
				.param("nombres", "Marta").param("apellidoPaterno", "Lagos")
				.param("email", "marta.lagos@andes.example.com").param("cargo", "Analista"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/empresas/1"))
				.andExpect(flash().attribute("mensajeExito", "Jefe directo agregado correctamente."));
		assertEquals(antesEmpresa1 + 1, jefes.findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(1L).size());
		assertEquals(antesEmpresa2, jefes.findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(2L).size());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void jefeConDatosInvalidosVuelveConErroresYLaEmpresa() throws Exception {
		String pagina = html(mvc.perform(post("/empresas/1/jefes").with(csrf()).param("email", "no-es-correo"))
				.andExpect(status().isOk()));
		contiene(pagina, "Los nombres son obligatorios", "El apellido paterno es obligatorio",
				"El cargo es obligatorio", "El correo electrónico no es válido", "Soluciones Digitales Andes SpA");
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void jefeConCorreoRepetidoMuestraLaAlertaGenerica() throws Exception {
		String pagina = html(mvc.perform(post("/empresas/1/jefes").with(csrf())
				.param("nombres", "Otra").param("apellidoPaterno", "Persona")
				.param("email", "carolina.vidal@electrosur.example.com").param("cargo", "Analista"))
				.andExpect(status().isOk()));
		contiene(pagina, "Ya existe una persona registrada con esos datos");
		noContiene(pagina, "Carolina Paz");
	}
}
