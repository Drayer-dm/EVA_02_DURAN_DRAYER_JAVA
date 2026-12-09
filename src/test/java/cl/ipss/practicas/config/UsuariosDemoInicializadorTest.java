package cl.ipss.practicas.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.Profesor;
import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.model.enums.Rol;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.repository.UsuarioRepository;

/**
 * Usuarios de demostración: una clave por rol, solo en el primer arranque y solo si está habilitado.
 * Las claves se generan al azar: no hay claves literales en el código.
 */
@ExtendWith(MockitoExtension.class)
class UsuariosDemoInicializadorTest {

	@Mock
	private UsuarioRepository usuarios;
	@Mock
	private EstudianteRepository estudiantes;
	@Mock
	private ProfesorRepository profesores;
	@Mock
	private PasswordEncoder codificador;

	private String claveEstudiante;
	private String claveProfesor;

	@BeforeEach
	void claves() {
		claveEstudiante = "E-" + UUID.randomUUID();
		claveProfesor = "P-" + UUID.randomUUID();
	}

	private UsuariosDemoInicializador inicializador(String claveE, String claveP) {
		return new UsuariosDemoInicializador(usuarios, estudiantes, profesores, codificador, claveE, claveP);
	}

	private static Estudiante estudiante(String email) {
		Estudiante e = new Estudiante();
		e.setEmail(email);
		return e;
	}

	private static Profesor profesor(String email) {
		Profesor p = new Profesor();
		p.setEmail(email);
		return p;
	}

	@Test
	void deshabilitadoNoRegistraElComponente() {
		ApplicationContextRunner runner = new ApplicationContextRunner()
				.withBean(UsuarioRepository.class, () -> usuarios)
				.withBean(EstudianteRepository.class, () -> estudiantes)
				.withBean(ProfesorRepository.class, () -> profesores)
				.withBean(PasswordEncoder.class, () -> codificador)
				.withUserConfiguration(UsuariosDemoInicializador.class);

		runner.run(ctx -> assertFalse(ctx.containsBean("usuariosDemoInicializador")));
		runner.withPropertyValues("app.usuarios-demo.habilitado=false")
				.run(ctx -> assertFalse(ctx.containsBean("usuariosDemoInicializador")));
		runner.withPropertyValues("app.usuarios-demo.habilitado=true",
				"app.usuarios-demo.clave-estudiante=" + claveEstudiante,
				"app.usuarios-demo.clave-profesor=" + claveProfesor)
				.run(ctx -> assertTrue(ctx.containsBean("usuariosDemoInicializador")));
		verifyNoInteractions(usuarios, estudiantes, profesores, codificador);
	}

	@Test
	void conLaTablaVaciaCreaUsuariosConUnHashPorRol() {
		when(usuarios.count()).thenReturn(0L);
		when(estudiantes.findAll()).thenReturn(List.of(estudiante("ana.perez@alumnos.example.com"),
				estudiante("luis.rojas@alumnos.example.com")));
		when(profesores.findAll()).thenReturn(List.of(profesor("marta.diaz@colegio.example.com")));
		when(codificador.encode(claveEstudiante)).thenReturn("hash-estudiante");
		when(codificador.encode(claveProfesor)).thenReturn("hash-profesor");

		inicializador(claveEstudiante, claveProfesor).run(null);

		ArgumentCaptor<Usuario> guardados = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarios, times(3)).save(guardados.capture());
		List<Usuario> lista = guardados.getAllValues();
		assertEquals(List.of("ana.perez", "luis.rojas", "marta.diaz"),
				lista.stream().map(Usuario::getUsername).toList());
		lista.stream().filter(u -> u.getRol() == Rol.ESTUDIANTE)
				.forEach(u -> assertEquals("hash-estudiante", u.getPasswordHash()));
		lista.stream().filter(u -> u.getRol() == Rol.PROFESOR)
				.forEach(u -> assertEquals("hash-profesor", u.getPasswordHash()));
		assertNotEquals(lista.get(0).getPasswordHash(), lista.get(2).getPasswordHash());
		// Cada clave se codifica una sola vez
		verify(codificador, times(1)).encode(claveEstudiante);
		verify(codificador, times(1)).encode(claveProfesor);
	}

	@Test
	void conLaTablaNoVaciaNoCreaNada() {
		when(usuarios.count()).thenReturn(1L);

		inicializador(claveEstudiante, claveProfesor).run(null);

		verify(usuarios, never()).save(any());
		verifyNoInteractions(estudiantes, profesores, codificador);
	}

	@Test
	void unaClaveCortaNoCreaNada() {
		inicializador("corta", claveProfesor).run(null);
		inicializador(claveEstudiante, "11 caracter").run(null);

		verify(usuarios, never()).save(any());
		verifyNoInteractions(estudiantes, profesores, codificador);
	}

	@Test
	void unaClaveVaciaNoCreaNada() {
		inicializador("", claveProfesor).run(null);
		inicializador(claveEstudiante, "   ").run(null);
		inicializador(null, claveProfesor).run(null);

		verify(usuarios, never()).save(any());
		verifyNoInteractions(estudiantes, profesores, codificador);
	}

	@Test
	void clavesIgualesEntreRolesNoCreanNada() {
		inicializador(claveEstudiante, claveEstudiante).run(null);

		verify(usuarios, never()).save(any());
		verifyNoInteractions(estudiantes, profesores, codificador);
	}

	@Test
	void noEscribeLasClavesEnElLog() {
		var logger = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory
				.getLogger(UsuariosDemoInicializador.class);
		var anexo = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
		anexo.start();
		logger.addAppender(anexo);
		try {
			inicializador(claveEstudiante, claveEstudiante).run(null);
			assertFalse(anexo.list.isEmpty());
			anexo.list.forEach(ev -> assertFalse(ev.getFormattedMessage().contains(claveEstudiante)));
		} finally {
			logger.detachAppender(anexo);
		}
	}
}
