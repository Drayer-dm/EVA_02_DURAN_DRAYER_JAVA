package cl.ipss.practicas.web;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Entrada al sistema: la raíz lleva a la lista de prácticas y /login muestra
 * la página propia de inicio de sesión (el POST de /login lo procesa Spring
 * Security, no este controlador).
 */
@Controller
public class InicioController {

	@GetMapping("/")
	public String inicio() {
		return "redirect:/practicas";
	}

	/**
	 * Página de login. Si el usuario ya inició sesión no tiene sentido mostrarla:
	 * se le lleva directo a sus prácticas.
	 */
	@GetMapping("/login")
	public String login(Authentication autenticacion) {
		if (autenticacion != null && autenticacion.isAuthenticated()
				&& !(autenticacion instanceof AnonymousAuthenticationToken)) {
			return "redirect:/practicas";
		}
		return "paginas/login";
	}
}
