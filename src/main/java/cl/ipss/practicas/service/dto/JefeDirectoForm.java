package cl.ipss.practicas.service.dto;

import cl.ipss.practicas.validation.Rut;
import cl.ipss.practicas.validation.RutValidator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del formulario para registrar un jefe directo en una empresa. El RUT es opcional.
 */
public class JefeDirectoForm {

	@NotNull(message = "La empresa es obligatoria")
	private Long empresaId;

	@Rut
	@Size(max = 12, message = "El RUT no puede superar los 12 caracteres")
	private String rut;

	@NotBlank(message = "Los nombres son obligatorios")
	@Size(max = 80, message = "Los nombres no pueden superar los 80 caracteres")
	private String nombres;

	@NotBlank(message = "El apellido paterno es obligatorio")
	@Size(max = 60, message = "El apellido paterno no puede superar los 60 caracteres")
	private String apellidoPaterno;

	@Size(max = 60, message = "El apellido materno no puede superar los 60 caracteres")
	private String apellidoMaterno;

	@NotBlank(message = "El correo electrónico es obligatorio")
	@Email(regexp = ".+@.+\\..+", message = "El correo electrónico no es válido")
	@Size(max = 120, message = "El correo no puede superar los 120 caracteres")
	private String email;

	@Pattern(regexp = "^\\+?([0-9] ?){8,16}$", message = "El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos)")
	@Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
	private String telefono;

	@NotBlank(message = "El cargo es obligatorio")
	@Size(max = 100, message = "El cargo no puede superar los 100 caracteres")
	private String cargo;

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}

	public String getRut() {
		return rut;
	}

	/** Normaliza el RUT: sin puntos ni espacios y con la K en mayúscula. */
	public void setRut(String rut) {
		this.rut = RutValidator.normalizar(rut);
	}

	public String getNombres() {
		return nombres;
	}

	public void setNombres(String nombres) {
		this.nombres = Textos.recortar(nombres);
	}

	public String getApellidoPaterno() {
		return apellidoPaterno;
	}

	public void setApellidoPaterno(String apellidoPaterno) {
		this.apellidoPaterno = Textos.recortar(apellidoPaterno);
	}

	public String getApellidoMaterno() {
		return apellidoMaterno;
	}

	public void setApellidoMaterno(String apellidoMaterno) {
		this.apellidoMaterno = Textos.vacioANulo(apellidoMaterno);
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = Textos.recortar(email);
	}

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = Textos.vacioANulo(telefono);
	}

	public String getCargo() {
		return cargo;
	}

	public void setCargo(String cargo) {
		this.cargo = Textos.recortar(cargo);
	}
}
