package cl.ipss.practicas.service.bitacora;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import cl.ipss.practicas.model.document.BitacoraCambio;
import cl.ipss.practicas.repository.mongo.BitacoraCambioRepository;

/**
 * Guarda en MongoDB la bitácora de cada cambio confirmado en PostgreSQL.
 *
 * <p>Decisión: se escribe solo DESPUÉS del commit (AFTER_COMMIT). Así, si
 * PostgreSQL hace rollback no quedan registros huérfanos en Mongo, que no
 * participa de esa transacción. El costo es que si Mongo falla tras el
 * commit se pierde esa línea de la bitácora; por eso el error solo se
 * registra en el log y NO se propaga: no se le debe fallar al usuario una
 * operación ya confirmada. El historial autoritativo de las prácticas es
 * Envers (practica_aud), que sí es transaccional con PostgreSQL.</p>
 */
@Component
public class BitacoraListener {

	private static final Logger log = LoggerFactory.getLogger(BitacoraListener.class);

	private final BitacoraCambioRepository bitacora;

	public BitacoraListener(BitacoraCambioRepository bitacora) {
		this.bitacora = bitacora;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void alConfirmarCambio(CambioRegistrado evento) {
		try {
			BitacoraCambio doc = new BitacoraCambio();
			doc.setEntidad(evento.entidad());
			doc.setEntidadId(evento.entidadId());
			doc.setOperacion(evento.operacion());
			doc.setUsuario(evento.usuario());
			doc.setRol(evento.rol());
			doc.setFecha(Instant.now());
			doc.setDatosAnteriores(evento.antes());
			doc.setDatosNuevos(evento.despues());
			bitacora.save(doc);
		} catch (RuntimeException e) {
			log.error("No se pudo guardar la bitácora en MongoDB ({} {} id={})", evento.operacion(),
					evento.entidad(), evento.entidadId(), e);
		}
	}
}
