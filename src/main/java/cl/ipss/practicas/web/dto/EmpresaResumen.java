package cl.ipss.practicas.web.dto;

/**
 * Datos de una empresa para la lista: solo lo que muestra la tarjeta, más la cantidad de jefes directos.
 */
public record EmpresaResumen(Long id, String razonSocial, String rubro, String comuna, String telefono,
		int cantidadJefes) {
}
