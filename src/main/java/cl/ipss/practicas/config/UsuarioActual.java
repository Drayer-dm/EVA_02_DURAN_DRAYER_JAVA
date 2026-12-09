package cl.ipss.practicas.config;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utilidad para conocer el usuario autenticado. Es estática porque también la
 * usa el listener de Envers, que Hibernate crea fuera de Spring.
 */
public final class UsuarioActual {

	/** Nombre que se registra cuando no hay un usuario autenticado. */
	public static final String SISTEMA = "sistema";

	private UsuarioActual() {
	}

	/**
	 * Devuelve el nombre del usuario autenticado o "sistema" si no hay nadie
	 * autenticado o la sesión es anónima.
	 */
	public static String nombre() {
		Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
		if (autenticacion == null || !autenticacion.isAuthenticated()
				|| autenticacion instanceof AnonymousAuthenticationToken) {
			return SISTEMA;
		}
		String nombre = autenticacion.getName();
		return (nombre == null || nombre.isBlank()) ? SISTEMA : nombre;
	}

	/** Devuelve el {@link UsuarioAutenticado} actual, o vacío si no hay sesión de usuario. */
	public static Optional<UsuarioAutenticado> autenticado() {
		Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
		if (autenticacion != null && autenticacion.isAuthenticated()
				&& autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
			return Optional.of(usuario);
		}
		return Optional.empty();
	}

	/** Igual que {@link #autenticado()}, pero falla si no hay usuario (los servicios lo exigen). */
	public static UsuarioAutenticado requerir() {
		return autenticado().orElseThrow(
				() -> new AuthenticationCredentialsNotFoundException("No hay un usuario autenticado"));
	}
}
