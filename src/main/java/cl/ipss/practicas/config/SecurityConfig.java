package cl.ipss.practicas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * Seguridad web: todo requiere iniciar sesión salvo el login y los recursos
 * estáticos. CSRF queda activado (valor por defecto de Spring Security).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain filtroSeguridad(HttpSecurity http) {
		http
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/login", "/css/**", "/js/**", "/img/**", "/error").permitAll()
						.anyRequest().authenticated())
				// Por ahora se usa la página de login por defecto de Spring.
				// TODO (vistas): usar la página propia con
				// .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/practicas", true).permitAll())
				.formLogin(Customizer.withDefaults())
				// Cierre de sesión solo por POST (con token CSRF)
				.logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout"))
				.headers(headers -> headers
						.frameOptions(frame -> frame.deny())
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN)))
		// TODO (vistas): agregar Content-Security-Policy cuando existan las plantillas
		// .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'"))
		;
		return http.build();
	}

	/** Bcrypt con prefijo {bcrypt}, que permite cambiar de algoritmo en el futuro. */
	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}
}
