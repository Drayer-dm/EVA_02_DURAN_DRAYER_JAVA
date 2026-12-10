package cl.ipss.practicas.config;

import java.io.IOException;

import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Corta los {@code POST /login} de usuarios o IP bloqueados antes de que lleguen
 * al AuthenticationManager: así un atacante no gasta bcrypt (CPU) con cada intento.
 * Redirige a {@code /login?error}, igual que un fallo normal, para no revelar que
 * existe un bloqueo ni que el usuario existe.
 *
 * <p>No es un bean: se crea en {@link SecurityConfig}. Si lo fuera, Spring Boot lo
 * registraría además como filtro de servlet fuera de la cadena de seguridad.</p>
 */
class FiltroBloqueoLogin extends OncePerRequestFilter {

	/** Coincide con POST /login teniendo en cuenta la ruta de contexto, igual que el filtro de Spring Security. */
	private static final RequestMatcher LOGIN = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST,
			"/login");

	private final IntentosLogin intentos;

	FiltroBloqueoLogin(IntentosLogin intentos) {
		this.intentos = intentos;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !LOGIN.matches(request);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (intentos.estaBloqueado(request.getParameter("username"), request.getRemoteAddr())) {
			response.sendRedirect(request.getContextPath() + "/login?error");
			return;
		}
		chain.doFilter(request, response);
	}
}
