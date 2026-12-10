package cl.ipss.practicas.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.model.enums.Rol;
import cl.ipss.practicas.repository.CarreraRepository;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.UsuarioRepository;

/** Límite de intentos por la cadena real de filtros, y cabecera Permissions-Policy. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LimiteLoginWebTest {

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
	private IntentosLogin intentos;

	// El limitador es un bean compartido por todas las pruebas del contexto: se limpia antes y después
	@BeforeEach
	@AfterEach
	void limpiarLimitador() {
		intentos.reiniciar();
	}

	@Test
	void trasCincoFallosLaClaveCorrectaTampocoEntra() throws Exception {
		String clave = UUID.randomUUID().toString();
		Estudiante e = new Estudiante();
		e.setRut("10.000.013-K");
		e.setNombres("Prueba");
		e.setApellidoPaterno("Limite");
		e.setEmail("limite.login@alumnos.example.com");
		e.setCarrera(carreras.findAll().get(0));
		estudiantes.saveAndFlush(e);
		Usuario u = new Usuario();
		u.setUsername("limite.login");
		u.setPasswordHash(codificador.encode(clave));
		u.setRol(Rol.ESTUDIANTE);
		u.setActivo(true);
		u.setPersona(e);
		usuarios.saveAndFlush(u);

		for (int i = 0; i < 5; i++) {
			mvc.perform(formLogin().user("limite.login").password(UUID.randomUUID().toString()))
					.andExpect(redirectedUrl("/login?error"));
		}
		// Sexto intento con la clave correcta: mismo mensaje genérico y sin sesión
		mvc.perform(formLogin().user("limite.login").password(clave))
				.andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void laRespuestaTraePermissionsPolicy() throws Exception {
		mvc.perform(get("/login")).andExpect(header().string("Permissions-Policy",
				"camera=(), microphone=(), geolocation=(), payment=()"));
	}
}
