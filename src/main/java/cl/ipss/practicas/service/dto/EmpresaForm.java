package cl.ipss.practicas.service.dto;

import cl.ipss.practicas.validation.Rut;
import cl.ipss.practicas.validation.RutValidator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del formulario para registrar una empresa.
 */
public class EmpresaForm {

	@NotBlank(message = "El RUT es obligatorio")
	@Rut
	@Size(max = 12, message = "El RUT no puede superar los 12 caracteres")
	private String rut;

	@NotBlank(message = "La razón social es obligatoria")
	@Size(max = 150, message = "La razón social no puede superar los 150 caracteres")
	private String razonSocial;

	@Size(max = 100, message = "El rubro no puede superar los 100 caracteres")
	private String rubro;

	@NotBlank(message = "La dirección es obligatoria")
	@Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
	private String direccion;

	@NotBlank(message = "La comuna es obligatoria")
	@Size(max = 80, message = "La comuna no puede superar los 80 caracteres")
	private String comuna;

	@NotBlank(message = "El teléfono es obligatorio")
	@Pattern(regexp = "^\\+?([0-9] ?){8,16}$", message = "El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos)")
	@Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
	private String telefono;

	@Email(regexp = ".+@.+\\..+", message = "El correo electrónico no es válido")
	@Size(max = 120, message = "El correo no puede superar los 120 caracteres")
	private String email;

	// Solo http(s): evita enlaces javascript: (XSS) cuando la vista muestre el sitio como enlace
	@Pattern(regexp = "^https?://\\S+$", message = "El sitio web debe comenzar con http:// o https://")
	@Size(max = 200, message = "El sitio web no puede superar los 200 caracteres")
	private String sitioWeb;

	public String getRut() {
		return rut;
	}

	/** Normaliza el RUT: sin puntos ni espacios y con la K en mayúscula. */
	public void setRut(String rut) {
		this.rut = RutValidator.normalizar(rut);
	}

	public String getRazonSocial() {
		return razonSocial;
	}

	public void setRazonSocial(String razonSocial) {
		this.razonSocial = Textos.recortar(razonSocial);
	}

	public String getRubro() {
		return rubro;
	}

	public void setRubro(String rubro) {
		this.rubro = Textos.vacioANulo(rubro);
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = Textos.recortar(direccion);
	}

	public String getComuna() {
		return comuna;
	}

	public void setComuna(String comuna) {
		this.comuna = Textos.recortar(comuna);
	}

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = Textos.vacioANulo(telefono);
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = Textos.vacioANulo(email);
	}

	public String getSitioWeb() {
		return sitioWeb;
	}

	public void setSitioWeb(String sitioWeb) {
		this.sitioWeb = Textos.vacioANulo(sitioWeb);
	}
}
