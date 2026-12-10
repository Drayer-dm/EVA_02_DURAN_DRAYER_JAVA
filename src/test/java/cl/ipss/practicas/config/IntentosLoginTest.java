package cl.ipss.practicas.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

/** Limitador de intentos de login con un reloj controlado por la prueba. */
class IntentosLoginTest {

	/** Reloj que la prueba avanza a mano. */
	private static final class RelojFijo extends Clock {
		private Instant ahora = Instant.parse("2026-01-01T10:00:00Z");

		void avanzar(Duration d) {
			ahora = ahora.plus(d);
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return ahora;
		}
	}

	private RelojFijo reloj;
	private IntentosLogin intentos;

	@BeforeEach
	void preparar() {
		reloj = new RelojFijo();
		intentos = new IntentosLogin(reloj, 5, 20, 15, 15, 10_000);
	}

	@Test
	void bloqueaAlQuintoFallo() {
		for (int i = 0; i < 4; i++) {
			intentos.registrarFallo("ana", "10.0.0." + i);
		}
		assertFalse(intentos.estaBloqueado("ana", "10.9.9.9"));
		intentos.registrarFallo("ana", "10.0.0.4");
		assertTrue(intentos.estaBloqueado("ana", "10.9.9.9"));
		assertFalse(intentos.estaBloqueado("otro", "10.9.9.9"));
	}

	@Test
	void normalizaElNombreDeUsuario() {
		for (int i = 0; i < 5; i++) {
			intentos.registrarFallo(i % 2 == 0 ? "  Ana " : "ANA", null);
		}
		assertTrue(intentos.estaBloqueado("ana", null));
	}

	@Test
	void seLiberaALos15Minutos() {
		for (int i = 0; i < 5; i++) {
			intentos.registrarFallo("ana", null);
		}
		reloj.avanzar(Duration.ofMinutes(14));
		assertTrue(intentos.estaBloqueado("ana", null));
		reloj.avanzar(Duration.ofMinutes(1));
		assertFalse(intentos.estaBloqueado("ana", null));
	}

	@Test
	void losFallosFueraDeLaVentanaNoSeAcumulan() {
		for (int i = 0; i < 4; i++) {
			intentos.registrarFallo("ana", null);
		}
		reloj.avanzar(Duration.ofMinutes(16));
		intentos.registrarFallo("ana", null);
		assertFalse(intentos.estaBloqueado("ana", null));
	}

	@Test
	void unExitoLimpiaAlUsuario() {
		for (int i = 0; i < 4; i++) {
			intentos.registrarFallo("ana", null);
		}
		intentos.alIngresar(new org.springframework.security.authentication.event.AuthenticationSuccessEvent(
				new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("Ana", "x")));
		intentos.registrarFallo("ana", null); // sería el quinto sin la limpieza
		assertFalse(intentos.estaBloqueado("ana", null));
	}

	@Test
	void laIpBloqueaAparte() {
		for (int i = 0; i < 20; i++) {
			intentos.registrarFallo("usuario" + i, "203.0.113.7");
		}
		// Ningún usuario llegó a 5, pero la IP sí a 20
		assertFalse(intentos.estaBloqueado("usuario0", null));
		assertTrue(intentos.estaBloqueado("usuario0", "203.0.113.7"));
		assertTrue(intentos.estaBloqueado("nuevo", "203.0.113.7"));
		assertFalse(intentos.estaBloqueado("nuevo", "203.0.113.8"));
	}

	@Test
	void laMemoriaEstaAcotada() {
		IntentosLogin chico = new IntentosLogin(reloj, 5, 20, 15, 15, 100);
		for (int i = 0; i < 1_000; i++) {
			chico.registrarFallo("inventado" + i, null);
		}
		assertTrue(chico.tamano() <= 100, "tamaño: " + chico.tamano());
		// Lleno: no registra usuarios nuevos, pero la IP sigue contando
		for (int i = 0; i < 20; i++) {
			chico.registrarFallo("otro-nuevo" + i, "198.51.100.1");
		}
		assertTrue(chico.estaBloqueado(null, "198.51.100.1"));
		assertTrue(chico.tamano() <= 200);
		// Tras caducar, se purga y vuelve a haber lugar
		reloj.avanzar(Duration.ofMinutes(20));
		chico.registrarFallo("despues", null);
		assertTrue(chico.tamano() < 100);
	}

	@Test
	void elLogLimpiaCaracteresDeControlYNuncaTraeClaves() {
		Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(IntentosLogin.class);
		ListAppender<ILoggingEvent> anexo = new ListAppender<>();
		anexo.start();
		logger.addAppender(anexo);
		try {
			for (int i = 0; i < 5; i++) {
				intentos.registrarFallo("ana\r\nFALSA linea\t", "10.0.0.1");
			}
			assertFalse(anexo.list.isEmpty());
			anexo.list.forEach(ev -> {
				String m = ev.getFormattedMessage();
				assertFalse(m.contains("\n") || m.contains("\r") || m.contains("\t"), m);
			});
			ILoggingEvent ultimo = anexo.list.get(anexo.list.size() - 1);
			assertEquals(ch.qos.logback.classic.Level.WARN, ultimo.getLevel());
			assertEquals(ch.qos.logback.classic.Level.INFO, anexo.list.get(0).getLevel());
		} finally {
			logger.detachAppender(anexo);
		}
	}
}
