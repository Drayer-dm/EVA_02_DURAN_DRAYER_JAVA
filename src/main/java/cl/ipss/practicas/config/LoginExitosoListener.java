package cl.ipss.practicas.config;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import cl.ipss.practicas.repository.UsuarioRepository;

/**
 * Actualiza usuario.ultimo_acceso cada vez que alguien inicia sesión con éxito.
 * No es transaccional a propósito: la escritura la hace un UPDATE directo del
 * repositorio (con su propia transacción), de modo que ningún fallo, ni siquiera
 * en el commit, puede romper el inicio de sesión.
 */
@Component
public class LoginExitosoListener {

	private static final Logger log = LoggerFactory.getLogger(LoginExitosoListener.class);

	private final UsuarioRepository usuarios;

	public LoginExitosoListener(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@EventListener
	public void alIniciarSesion(AuthenticationSuccessEvent evento) {
		if (!(evento.getAuthentication().getPrincipal() instanceof UsuarioAutenticado principal)) {
			return;
		}
		try {
			usuarios.registrarAcceso(principal.getUsuarioId(), LocalDateTime.now());
		} catch (RuntimeException e) {
			// Un fallo al anotar la fecha no debe impedir el ingreso del usuario
			log.warn("No se pudo actualizar el último acceso del usuario {}", principal.getUsername(), e);
		}
	}
}
