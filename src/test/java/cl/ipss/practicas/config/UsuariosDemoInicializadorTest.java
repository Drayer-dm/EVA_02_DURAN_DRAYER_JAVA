package cl.ipss.practicas.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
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
 * Usuarios de demostración: una clave distinta por usuario, derivada de un secreto con HMAC-SHA256,
 * solo en el primer arranque y solo si está habilitado. El secreto de las pruebas es solo de prueba.
 */
@ExtendWith(MockitoExtension.class)
class UsuariosDemoInicializadorTest {

	private static final String SECRETO = "s".repeat(40);

	@Mock
	private UsuarioRepository usuarios;
	@Mock
	private EstudianteRepository estudiantes;
	@Mock
	private ProfesorRepository profesores;
	@Mock
	private PasswordEncoder codificador;

	private UsuariosDemoInicializador inicializador(String secreto) {
		return new UsuariosDemoInicializador(usuarios, estudiantes, profesores, codificador, secreto);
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
	void vectorDeControlCoincideConElScript() {
		// El mismo valor que calcula scripts/claves-demo.sh con openssl
		assertEquals("3e0c1fe4fc3235afb37b", UsuariosDemoInicializador.claveDe("x".repeat(40), "valentina.soto"));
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
		runner.withPropertyValues("app.usuarios-demo.habilitado=true", "app.usuarios-demo.secreto=" + SECRETO)
				.run(ctx -> assertTrue(ctx.containsBean("usuariosDemoInicializador")));
		verifyNoInteractions(usuarios, estudiantes, profesores, codificador);
	}

	@Test
	void conLaTablaVaciaCreaUsuariosConUnaClaveDistintaCadaUno() {
		when(usuarios.count()).thenReturn(0L);
		when(estudiantes.findAll()).thenReturn(List.of(estudiante("ana.perez@alumnos.example.com"),
				estudiante("luis.rojas@alumnos.example.com")));
		when(profesores.findAll()).thenReturn(List.of(profesor("marta.diaz@colegio.example.com")));
		when(codificador.encode(anyString())).thenAnswer(i -> "hash:" + i.getArgument(0));

		inicializador(SECRETO).run(null);

		ArgumentCaptor<Usuario> guardados = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarios, times(3)).save(guardados.capture());
		List<Usuario> lista = guardados.getAllValues();
		assertEquals(List.of("ana.perez", "luis.rojas", "marta.diaz"),
				lista.stream().map(Usuario::getUsername).toList());
		assertEquals(List.of(Rol.ESTUDIANTE, Rol.ESTUDIANTE, Rol.PROFESOR), lista.stream().map(Usuario::getRol).toList());
		for (Usuario u : lista) {
			assertEquals("hash:" + UsuariosDemoInicializador.claveDe(SECRETO, u.getUsername()), u.getPasswordHash());
		}
		// Dos estudiantes no comparten clave
		assertNotEquals(lista.get(0).getPasswordHash(), lista.get(1).getPasswordHash());
	}

	@Test
	void conLaTablaNoVaciaNoCreaNada() {
		when(usuarios.count()).thenReturn(1L);

		inicializador(SECRETO).run(null);

		verify(usuarios, never()).save(any());
		verifyNoInteractions(estudiantes, profesores, codificador);
	}

	@Test
	void unSecretoCortoOVacioNoCreaNada() {
		inicializador("s".repeat(31)).run(null);
		inicializador("").run(null);
		inicializador("   ").run(null);
		inicializador(null).run(null);

		verify(usuarios, never()).save(any());
		verifyNoInteractions(estudiantes, profesores, codificador);
	}

	@Test
	void noEscribeElSecretoNiLasClavesEnElLog() {
		var logger = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory
				.getLogger(UsuariosDemoInicializador.class);
		var anexo = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
		anexo.start();
		logger.addAppender(anexo);
		try {
			String corto = "secreto-corto-" + "c".repeat(5);
			inicializador(corto).run(null);
			assertFalse(anexo.list.isEmpty());
			anexo.list.forEach(ev -> assertFalse(ev.getFormattedMessage().contains(corto)));

			// Con secreto válido también: ni el secreto ni ninguna clave aparecen
			anexo.list.clear();
			when(usuarios.count()).thenReturn(0L);
			when(estudiantes.findAll()).thenReturn(List.of(estudiante("ana.perez@alumnos.example.com")));
			when(profesores.findAll()).thenReturn(List.of());
			when(codificador.encode(anyString())).thenReturn("hash");
			inicializador(SECRETO).run(null);
			String clave = UsuariosDemoInicializador.claveDe(SECRETO, "ana.perez");
			assertFalse(anexo.list.isEmpty());
			anexo.list.forEach(ev -> {
				assertFalse(ev.getFormattedMessage().contains(SECRETO));
				assertFalse(ev.getFormattedMessage().contains(clave));
			});
		} finally {
			logger.detachAppender(anexo);
		}
	}
}
