package cl.ipss.practicas.model.entity;

import cl.ipss.practicas.validation.Rut;
import cl.ipss.practicas.validation.RutValidator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Empresa donde un estudiante realiza su práctica.
 */
@Entity
@Table(name = "empresa")
public class Empresa extends EntidadAuditable {

	@NotBlank(message = "El RUT es obligatorio")
	@Rut
	@Size(max = 12, message = "El RUT no puede superar los 12 caracteres")
	@Column(name = "rut", nullable = false, length = 12)
	private String rut;

	@NotBlank(message = "La razón social es obligatoria")
	@Size(max = 150, message = "La razón social no puede superar los 150 caracteres")
	@Column(name = "razon_social", nullable = false, length = 150)
	private String razonSocial;

	@Size(max = 100, message = "El rubro no puede superar los 100 caracteres")
	@Column(name = "rubro", length = 100)
	private String rubro;

	@NotBlank(message = "La dirección es obligatoria")
	@Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
	@Column(name = "direccion", nullable = false, length = 200)
	private String direccion;

	@NotBlank(message = "La comuna es obligatoria")
	@Size(max = 80, message = "La comuna no puede superar los 80 caracteres")
	@Column(name = "comuna", nullable = false, length = 80)
	private String comuna;

	@NotBlank(message = "El teléfono es obligatorio")
	@Pattern(regexp = "^\\+?([0-9] ?){8,16}$", message = "El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos)")
	@Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
	@Column(name = "telefono", nullable = false, length = 20)
	private String telefono;

	// Además del formato estándar exige un punto tras la @, igual que el CHECK de la BD
	@Email(regexp = ".+@.+\\..+", message = "El correo electrónico no es válido")
	@Size(max = 120, message = "El correo no puede superar los 120 caracteres")
	@Column(name = "email", length = 120)
	private String email;

	// Solo http(s): evita enlaces javascript: (XSS) cuando la vista muestre el sitio como enlace
	@Pattern(regexp = "^https?://\\S+$", message = "El sitio web debe comenzar con http:// o https://")
	@Size(max = 200, message = "El sitio web no puede superar los 200 caracteres")
	@Column(name = "sitio_web", length = 200)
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
		this.razonSocial = razonSocial;
	}

	public String getRubro() {
		return rubro;
	}

	public void setRubro(String rubro) {
		this.rubro = rubro;
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = direccion;
	}

	public String getComuna() {
		return comuna;
	}

	public void setComuna(String comuna) {
		this.comuna = comuna;
	}

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = telefono;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getSitioWeb() {
		return sitioWeb;
	}

	public void setSitioWeb(String sitioWeb) {
		this.sitioWeb = sitioWeb;
	}
}
