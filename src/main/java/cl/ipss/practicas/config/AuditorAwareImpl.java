package cl.ipss.practicas.config;

import java.util.Optional;

import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

/**
 * Indica a Spring Data JPA quién hace el cambio, para llenar las columnas
 * creado_por y modificado_por.
 */
@Component("auditorAware")
public class AuditorAwareImpl implements AuditorAware<String> {

	@Override
	public Optional<String> getCurrentAuditor() {
		return Optional.of(UsuarioActual.nombre());
	}
}
