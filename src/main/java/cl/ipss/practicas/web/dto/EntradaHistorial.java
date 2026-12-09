package cl.ipss.practicas.web.dto;

import java.util.List;

/**
 * Una línea del historial de cambios de una práctica, lista para mostrar.
 *
 * @param fecha            fecha y hora en horario de Chile (dd-MM-aaaa HH:mm)
 * @param usuario          usuario que hizo el cambio
 * @param operacion        "Creada", "Actualizada" o "Eliminada"
 * @param camposCambiados  nombres legibles de los campos que cambiaron (solo en las actualizaciones)
 */
public record EntradaHistorial(String fecha, String usuario, String operacion, List<String> camposCambiados) {
}
