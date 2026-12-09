package cl.ipss.practicas.service.bitacora;

import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import cl.ipss.practicas.config.UsuarioActual;
import cl.ipss.practicas.config.UsuarioAutenticado;
import cl.ipss.practicas.model.enums.Operacion;

/**
 * Publica el evento {@link CambioRegistrado} con el usuario y rol actuales.
 * Debe llamarse dentro de la transacción de la escritura: el listener solo
 * actúa si esa transacción termina con commit.
 */
@Component
public class BitacoraPublicador {

	private final ApplicationEventPublisher publicador;

	public BitacoraPublicador(ApplicationEventPublisher publicador) {
		this.publicador = publicador;
	}

	public void registrar(String entidad, Long entidadId, Operacion operacion, Map<String, Object> antes,
			Map<String, Object> despues) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		publicador.publishEvent(new CambioRegistrado(entidad, entidadId, operacion, antes, despues,
				usuario.getUsername(), usuario.getRol().name()));
	}
}
