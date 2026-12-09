package cl.ipss.practicas.web.dto;

import java.util.List;

/**
 * Grupo de opciones con título, para un select con {@code <optgroup>} (por ejemplo jefes directos por empresa).
 */
public record GrupoOpciones(String etiqueta, List<Opcion> opciones) {
}
