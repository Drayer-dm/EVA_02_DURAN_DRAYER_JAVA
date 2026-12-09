package cl.ipss.practicas.service.bitacora;

import java.util.Map;

import cl.ipss.practicas.model.enums.Operacion;

/**
 * Evento de dominio: se cambió un registro. Lleva solo campos de negocio
 * (ids, fechas ISO, estados y textos); nunca hashes ni datos sensibles.
 *
 * @param antes   estado anterior (null al crear)
 * @param despues estado nuevo (null al eliminar)
 */
public record CambioRegistrado(String entidad, Long entidadId, Operacion operacion, Map<String, Object> antes,
		Map<String, Object> despues, String usuario, String rol) {
}
