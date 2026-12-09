package cl.ipss.practicas.config;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.model.enums.Rol;
import cl.ipss.practicas.repository.CarreraRepository;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;

/**
 * Login real por la cadena de filtros (formLogin de MockMvc). La prueba es @Transactional: el
 * usuario que crea se deshace al terminar y MockMvc corre en el mismo hilo, así que lo ve.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginRealTest {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UsuarioRepository usuarios;
	@Autowired
	private EstudianteRepository estudiantes;
	@Autowired
	private CarreraRepository carreras;
	@Autowired
	private PasswordEncoder codificador;
	@Autowired
	private EntityManager em;

	/** Crea un estudiante con usuario; la clave es aleatoria (nada de claves en el código). */
	private Usuario crearUsuario(String username, String clave, boolean activo) {
		Estudiante e = new Estudiante();
		e.setRut("10.000.013-K");
		e.setNombres("Prueba");
		e.setApellidoPaterno("Ingreso");
		e.setEmail(username + "@alumnos.example.com");
		e.setCarrera(carreras.findAll().get(0));
		estudiantes.saveAndFlush(e);

		Usuario u = new Usuario();
		u.setUsername(username);
		u.setPasswordHash(codificador.encode(clave));
		u.setRol(Rol.ESTUDIANTE);
		u.setActivo(activo);
		u.setPersona(e);
		return usuarios.saveAndFlush(u);
	}

	@Test
	void loginCorrectoAutenticaYRedirige() throws Exception {
		String clave = UUID.randomUUID().toString();
		crearUsuario("login.ok", clave, true);

		mvc.perform(formLogin().user("login.ok").password(clave))
				.andExpect(authenticated().withUsername("login.ok").withRoles("ESTUDIANTE"));
	}

	@Test
	void claveIncorrectaEsRechazada() throws Exception {
		crearUsuario("login.mala", UUID.randomUUID().toString(), true);

		mvc.perform(formLogin().user("login.mala").password(UUID.randomUUID().toString()))
				.andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void usuarioInactivoEsRechazadoAunqueLaClaveSeaCorrecta() throws Exception {
		String clave = UUID.randomUUID().toString();
		crearUsuario("login.inactivo", clave, false);

		mvc.perform(formLogin().user("login.inactivo").password(clave))
				.andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void elIdDeSesionCambiaTrasElLogin() throws Exception {
		String clave = UUID.randomUUID().toString();
		crearUsuario("login.sesion", clave, true);
		MockHttpSession sesion = new MockHttpSession();
		String idAntes = sesion.getId();

		// Spring Security solo cambia la sesión si el cliente la envió (id solicitado y válido)
		MvcResult resultado = mvc.perform(post("/login").session(sesion).with(csrf())
				.with(peticion -> {
					peticion.setRequestedSessionId(idAntes);
					return peticion;
				})
				.param("username", "login.sesion").param("password", clave))
				.andExpect(authenticated()).andReturn();

		assertNotEquals(idAntes, resultado.getRequest().getSession().getId());
	}

	@Test
	void elUltimoAccesoSeActualizaPorElCaminoReal() throws Exception {
		String clave = UUID.randomUUID().toString();
		crearUsuario("login.acceso", clave, true);
		em.clear();
		assertNull(usuarios.findByUsername("login.acceso").orElseThrow().getUltimoAcceso());

		mvc.perform(formLogin().user("login.acceso").password(clave)).andExpect(authenticated());
		em.clear();

		assertNotNull(usuarios.findByUsername("login.acceso").orElseThrow().getUltimoAcceso());
	}

	@Test
	void unLoginFallidoNoActualizaElUltimoAcceso() throws Exception {
		crearUsuario("login.fallido", UUID.randomUUID().toString(), true);

		mvc.perform(formLogin().user("login.fallido").password(UUID.randomUUID().toString()))
				.andExpect(unauthenticated());
		em.clear();

		assertNull(usuarios.findByUsername("login.fallido").orElseThrow().getUltimoAcceso());
	}
}
