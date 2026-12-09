package cl.ipss.practicas.repository.mongo;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import cl.ipss.practicas.model.document.BitacoraCambio;

/**
 * Acceso a la bitácora de cambios en MongoDB. El usuario de la app solo puede
 * leer e insertar, por eso no se debe usar update ni delete.
 */
public interface BitacoraCambioRepository extends MongoRepository<BitacoraCambio, String> {

	/** Historial de un registro, del cambio más reciente al más antiguo. */
	List<BitacoraCambio> findByEntidadAndEntidadIdOrderByFechaDesc(String entidad, Long entidadId);
}
