package cl.ipss.practicas.seguridad;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import cl.ipss.practicas.config.UsuarioAutenticado;
import cl.ipss.practicas.model.enums.Rol;

/**
 * Construye el contexto de seguridad de las anotaciones @ComoEstudiante y @ComoProfesor
 * con un {@link UsuarioAutenticado} (sin clave y sin pasar por la BD).
 */
public final class UsuarioSimuladoFactory {

	private UsuarioSimuladoFactory() {
	}

	static SecurityContext contexto(long personaId, String username, Rol rol) {
		String nombre = username.isBlank() ? "prueba-" + rol.name().toLowerCase() + "-" + personaId : username;
		UsuarioAutenticado principal = new UsuarioAutenticado(-personaId, personaId, nombre, null, rol,
				"Usuario de prueba " + personaId, true);
		SecurityContext contexto = SecurityContextHolder.createEmptyContext();
		contexto.setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
		return contexto;
	}

	public static class FactoryEstudiante implements WithSecurityContextFactory<ComoEstudiante> {
		@Override
		public SecurityContext createSecurityContext(ComoEstudiante anotacion) {
			return contexto(anotacion.personaId(), anotacion.username(), Rol.ESTUDIANTE);
		}
	}

	public static class FactoryProfesor implements WithSecurityContextFactory<ComoProfesor> {
		@Override
		public SecurityContext createSecurityContext(ComoProfesor anotacion) {
			return contexto(anotacion.personaId(), anotacion.username(), Rol.PROFESOR);
		}
	}
}
