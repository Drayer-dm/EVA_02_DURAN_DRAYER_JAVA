package cl.ipss.practicas.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * Seguridad web: todo requiere iniciar sesión salvo el login y los recursos
 * estáticos. CSRF queda activado (valor por defecto de Spring Security).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	/** Política de seguridad de contenido (Content-Security-Policy). */
	static final String POLITICA_CSP = "default-src 'self'; "
			+ "img-src 'self' data:; "
			+ "style-src 'self'; "
			+ "script-src 'self'; "
			+ "object-src 'none'; "
			+ "base-uri 'self'; "
			+ "form-action 'self'; "
			+ "frame-ancestors 'none'";

	/** Permissions-Policy: funciones del navegador que la app no necesita. */
	static final String POLITICA_PERMISOS = "camera=(), microphone=(), geolocation=(), payment=()";

	/** Reloj del sistema como bean, para poder fijarlo en las pruebas del limitador de login. */
	@Bean
	Clock reloj() {
		return Clock.systemUTC();
	}

	@Bean
	SecurityFilterChain filtroSeguridad(HttpSecurity http, IntentosLogin intentosLogin) {
		http
				// Límite de intentos: corta el POST /login bloqueado antes de gastar bcrypt
				.addFilterBefore(new FiltroBloqueoLogin(intentosLogin), UsernamePasswordAuthenticationFilter.class)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/login", "/css/**", "/js/**", "/img/**", "/error").permitAll()
						.anyRequest().authenticated())
				// Página de login propia (templates/paginas/login.html). Tras ingresar
				// siempre se va a la lista de prácticas; un error vuelve con ?error
				// y la página muestra un mensaje genérico.
				.formLogin(form -> form
						.loginPage("/login")
						.defaultSuccessUrl("/practicas", true)
						.failureUrl("/login?error")
						.permitAll())
				// Cierre de sesión solo por POST (con token CSRF)
				.logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout"))
				.headers(headers -> headers
						.frameOptions(frame -> frame.deny())
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN))
						// CSP: solo recursos propios. Sin scripts ni estilos en línea, así un
						// texto malicioso guardado en la BD no puede ejecutar código (XSS).
						// data: en imágenes solo para los íconos y la textura del CSS.
						.contentSecurityPolicy(csp -> csp.policyDirectives(POLITICA_CSP))
						// La app no usa cámara, micrófono, ubicación ni pagos: se niegan al navegador
						.permissionsPolicyHeader(permisos -> permisos.policy(POLITICA_PERMISOS)));
		return http.build();
	}

	/** Bcrypt con prefijo {bcrypt}, que permite cambiar de algoritmo en el futuro. */
	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}
}
