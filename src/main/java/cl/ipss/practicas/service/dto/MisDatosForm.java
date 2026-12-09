package cl.ipss.practicas.service.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que el estudiante puede cambiar de su propio perfil (teléfono y dirección).
 */
public class MisDatosForm {

	@Pattern(regexp = "^\\+?([0-9] ?){8,16}$", message = "El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos)")
	@Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
	private String telefono;

	@Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
	private String direccion;

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = Textos.vacioANulo(telefono);
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = Textos.vacioANulo(direccion);
	}
}
