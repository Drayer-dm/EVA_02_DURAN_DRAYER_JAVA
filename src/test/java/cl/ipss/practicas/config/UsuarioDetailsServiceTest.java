package cl.ipss.practicas.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.Profesor;
import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.model.enums.Rol;
import cl.ipss.practicas.repository.CarreraRepository;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;

/**
 * Carga de usuarios para el login y actualización del último acceso. Crea sus
 * propias personas y usuarios dentro de la prueba (se deshacen al terminar).
 */
@SpringBootTest
@Transactional
class UsuarioDetailsServiceTest {

	@Autowired
	private UsuarioDetailsService detalles;
	@Autowired
	private UsuarioRepository usuarios;
	@Autowired
	private EstudianteRepository estudiantes;
	@Autowired
	private ProfesorRepository profesores;
	@Autowired
	private CarreraRepository carreras;
	@Autowired
	private ApplicationEventPublisher publicador;
	@Autowired
	private EntityManager em;

	private Usuario crearEstudiante(String username, boolean activo) {
		Estudiante e = new Estudiante();
		e.setRut("10.000.013-K");
		e.setNombres("Prueba");
		e.setApellidoPaterno("Login");
		e.setEmail(username + "@alumnos.example.com");
		e.setCarrera(carreras.findAll().get(0));
		estudiantes.saveAndFlush(e);
		return guardarUsuario(username, Rol.ESTUDIANTE, activo, e.getId(), e);
	}

	private Usuario guardarUsuario(String username, Rol rol, boolean activo, Long personaId,
			cl.ipss.practicas.model.entity.Persona persona) {
		Usuario u = new Usuario();
		u.setUsername(username);
		u.setPasswordHash("{noop}no-se-usa");
		u.setRol(rol);
		u.setActivo(activo);
		u.setPersona(persona);
		return usuarios.saveAndFlush(u);
	}

	@Test
	void cargaElUsuarioConSusAutoridades() {
		Usuario u = crearEstudiante("prueba.login", true);
		em.clear();

		UserDetails d = detalles.loadUserByUsername("prueba.login");

		assertTrue(d.isEnabled());
		assertEquals(List.of("ROLE_ESTUDIANTE"),
				d.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
		UsuarioAutenticado principal = (UsuarioAutenticado) d;
		assertEquals(u.getId(), principal.getUsuarioId());
		assertEquals(u.getPersona().getId(), principal.getPersonaId());
		assertEquals(Rol.ESTUDIANTE, principal.getRol());
		assertEquals("Prueba Login", principal.getNombreCompleto());
	}

	@Test
	void usuarioProfesorTieneRolProfesor() {
		Profesor p = new Profesor();
		p.setRut("10.000.013-K");
		p.setNombres("Prueba");
		p.setApellidoPaterno("Docente");
		p.setEmail("prueba.docente@colegio.example.com");
		profesores.saveAndFlush(p);
		guardarUsuario("prueba.docente", Rol.PROFESOR, true, p.getId(), p);
		em.clear();

		UserDetails d = detalles.loadUserByUsername("prueba.docente");
		assertEquals("ROLE_PROFESOR", d.getAuthorities().iterator().next().getAuthority());
	}

	@Test
	void usuarioInactivoQuedaDeshabilitado() {
		crearEstudiante("prueba.inactivo", false);
		em.clear();
		assertFalse(detalles.loadUserByUsername("prueba.inactivo").isEnabled());
	}

	@Test
	void usuarioInexistenteLanzaExcepcion() {
		org.junit.jupiter.api.Assertions.assertThrows(UsernameNotFoundException.class,
				() -> detalles.loadUserByUsername("no.existe"));
	}

	@Test
	void elLoginExitosoActualizaElUltimoAcceso() {
		Usuario u = crearEstudiante("prueba.acceso", true);
		assertNull(u.getUltimoAcceso());
		em.clear();
		UserDetails d = detalles.loadUserByUsername("prueba.acceso");

		publicador.publishEvent(new AuthenticationSuccessEvent(
				UsernamePasswordAuthenticationToken.authenticated(d, null, d.getAuthorities())));
		em.flush();
		em.clear();

		assertNotNull(usuarios.findByUsername("prueba.acceso").orElseThrow().getUltimoAcceso());
	}

	@Test
	void elPrincipalNoExponeLaClaveEnTexto() {
		crearEstudiante("prueba.toString", true);
		em.clear();
		UsuarioAutenticado d = (UsuarioAutenticado) detalles.loadUserByUsername("prueba.toString");
		assertFalse(d.toString().contains("noop"));
		d.eraseCredentials();
		assertNull(d.getPassword());
	}
}
