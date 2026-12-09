package cl.ipss.practicas.web.dto;

/**
 * Una opción de un combo (select): solo el valor (id) y el texto visible.
 * Se usa en vez de las entidades para no enviar RUT, correo ni teléfono al HTML.
 */
public record Opcion(String valor, String etiqueta) {
}
