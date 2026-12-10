package cl.ipss.practicas.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Limitador de intentos de inicio de sesión, en memoria.
 *
 * <p>Por qué existe: los nombres de usuario son públicos y cada intento cuesta un
 * bcrypt; con poca CPU, unos pocos POST por segundo dejarían la app sin responder.
 * Se cuentan los fallos por usuario (5 en 15 min) y por IP (20 en 15 min); al
 * llegar al límite se bloquea 15 min. El estado vive en memoria porque la app
 * corre en una sola instancia: si se escala a varias, hay que moverlo a un almacén
 * compartido.</p>
 *
 * <p>La memoria está acotada: hay un tope de entradas, se purgan las caducadas y,
 * si aun así está lleno, no se registran usuarios nuevos (sí se sigue contando por
 * IP, con un tope propio más amplio). Así, miles de nombres inventados no
 * agotan la memoria. Nunca se registra la clave intentada.</p>
 */
@Component
public class IntentosLogin {

	private static final Logger log = LoggerFactory.getLogger(IntentosLogin.class);

	static final int LARGO_MAXIMO_USERNAME = 50;
	/** Mínimo de tiempo entre dos purgas completas, para que llenar el mapa no cueste CPU en cada intento. */
	private static final Duration INTERVALO_PURGA = Duration.ofSeconds(10);

	/** Fallos acumulados de una clave y, si corresponde, hasta cuándo está bloqueada. */
	private static final class Registro {
		int fallos;
		Instant inicioVentana;
		Instant bloqueadoHasta;

		Registro(Instant ahora) {
			this.inicioVentana = ahora;
		}

		boolean caducado(Instant ahora, Duration ventana) {
			return bloqueadoHasta != null ? !ahora.isBefore(bloqueadoHasta)
					: !ahora.isBefore(inicioVentana.plus(ventana));
		}

		boolean bloqueado(Instant ahora) {
			return bloqueadoHasta != null && ahora.isBefore(bloqueadoHasta);
		}
	}

	private final Map<String, Registro> registros = new ConcurrentHashMap<>();
	private final Clock reloj;
	private final int maxFallosUsuario;
	private final int maxFallosIp;
	private final Duration ventana;
	private final Duration bloqueo;
	private final int maxEntradas;
	private volatile Instant ultimaPurga = Instant.MIN;

	public IntentosLogin(Clock reloj,
			@Value("${app.login.max-fallos-usuario:5}") int maxFallosUsuario,
			@Value("${app.login.max-fallos-ip:20}") int maxFallosIp,
			@Value("${app.login.ventana-minutos:15}") int ventanaMinutos,
			@Value("${app.login.bloqueo-minutos:15}") int bloqueoMinutos,
			@Value("${app.login.max-entradas:10000}") int maxEntradas) {
		this.reloj = reloj;
		this.maxFallosUsuario = maxFallosUsuario;
		this.maxFallosIp = maxFallosIp;
		this.ventana = Duration.ofMinutes(ventanaMinutos);
		this.bloqueo = Duration.ofMinutes(bloqueoMinutos);
		this.maxEntradas = maxEntradas;
	}

	// ------------------------------------------------------------------
	// Eventos de Spring Security
	// ------------------------------------------------------------------

	@EventListener
	public void alFallar(AuthenticationFailureBadCredentialsEvent evento) {
		Authentication autenticacion = evento.getAuthentication();
		registrarFallo(autenticacion.getName(), ipDe(autenticacion));
	}

	@EventListener
	public void alIngresar(AuthenticationSuccessEvent evento) {
		// Un acierto limpia al usuario; la IP no, para que quien adivina una cuenta no reinicie su contador
		registros.remove(claveUsuario(evento.getAuthentication().getName()));
	}

	// ------------------------------------------------------------------
	// API
	// ------------------------------------------------------------------

	/** Suma un fallo al usuario y a la IP (cualquiera puede ser null). */
	public void registrarFallo(String usuario, String ip) {
		String nombre = normalizar(usuario);
		boolean usuarioBloqueado = false;
		boolean ipBloqueada = false;
		if (nombre != null) {
			usuarioBloqueado = sumar("u:" + nombre, maxFallosUsuario, maxEntradas);
		}
		if (ip != null) {
			// Tope más amplio para las IP, así un atacante con muchos nombres no deja de contarse
			ipBloqueada = sumar("ip:" + ip, maxFallosIp, maxEntradas * 2);
		}
		if (usuarioBloqueado) {
			log.warn("Login bloqueado por {} minutos: demasiados fallos del usuario '{}' (IP {})",
					bloqueo.toMinutes(), limpiarParaLog(nombre), limpiarParaLog(ip));
		} else if (ipBloqueada) {
			log.warn("Login bloqueado por {} minutos: demasiados fallos desde la IP {} (último usuario '{}')",
					bloqueo.toMinutes(), limpiarParaLog(ip), limpiarParaLog(nombre));
		} else {
			log.info("Intento de login fallido del usuario '{}' desde la IP {}", limpiarParaLog(nombre),
					limpiarParaLog(ip));
		}
	}

	/** true si el usuario o la IP están hoy bloqueados. */
	public boolean estaBloqueado(String usuario, String ip) {
		Instant ahora = reloj.instant();
		String nombre = normalizar(usuario);
		return (nombre != null && bloqueada("u:" + nombre, ahora)) || (ip != null && bloqueada("ip:" + ip, ahora));
	}

	/** Borra todo el estado (para las pruebas). */
	public void reiniciar() {
		registros.clear();
		ultimaPurga = Instant.MIN;
	}

	/** Cantidad de claves en memoria (para las pruebas). */
	int tamano() {
		return registros.size();
	}

	// ------------------------------------------------------------------
	// Interno
	// ------------------------------------------------------------------

	private boolean bloqueada(String clave, Instant ahora) {
		Registro r = registros.get(clave);
		return r != null && r.bloqueado(ahora);
	}

	/** Suma un fallo a la clave; devuelve true si con este fallo empieza el bloqueo. */
	private boolean sumar(String clave, int limite, int tope) {
		Instant ahora = reloj.instant();
		if (!registros.containsKey(clave) && registros.size() >= tope) {
			purgar(ahora);
			if (registros.size() >= tope) {
				return false; // lleno: no se registran claves nuevas
			}
		}
		boolean[] empiezaBloqueo = { false };
		registros.compute(clave, (k, actual) -> {
			Registro r = (actual == null || actual.caducado(ahora, ventana)) ? new Registro(ahora) : actual;
			if (r.bloqueado(ahora)) {
				return r;
			}
			r.fallos++;
			if (r.fallos >= limite) {
				r.bloqueadoHasta = ahora.plus(bloqueo);
				empiezaBloqueo[0] = true;
			}
			return r;
		});
		return empiezaBloqueo[0];
	}

	private void purgar(Instant ahora) {
		if (ultimaPurga.plus(INTERVALO_PURGA).isAfter(ahora)) {
			return;
		}
		ultimaPurga = ahora;
		registros.entrySet().removeIf(e -> e.getValue().caducado(ahora, ventana));
	}

	private static String claveUsuario(String usuario) {
		return "u:" + normalizar(usuario);
	}

	/** Recorta, pasa a minúsculas y limita el largo; null si queda vacío. */
	static String normalizar(String usuario) {
		if (usuario == null) {
			return null;
		}
		String n = usuario.trim().toLowerCase();
		if (n.length() > LARGO_MAXIMO_USERNAME) {
			n = n.substring(0, LARGO_MAXIMO_USERNAME);
		}
		return n.isEmpty() ? null : n;
	}

	/** Quita saltos de línea y demás caracteres de control: un nombre de usuario no puede falsificar líneas del log. */
	static String limpiarParaLog(String texto) {
		if (texto == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(texto.length());
		for (int i = 0; i < texto.length(); i++) {
			char c = texto.charAt(i);
			sb.append(Character.isISOControl(c) ? '_' : c);
		}
		return sb.toString();
	}

	/** IP del cliente: la de los detalles del evento o, si no hay, la de la petición en curso. */
	private static String ipDe(Authentication autenticacion) {
		if (autenticacion.getDetails() instanceof WebAuthenticationDetails detalles) {
			return detalles.getRemoteAddress();
		}
		RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
		if (atributos instanceof ServletRequestAttributes servlet) {
			return servlet.getRequest().getRemoteAddr();
		}
		return null;
	}
}
