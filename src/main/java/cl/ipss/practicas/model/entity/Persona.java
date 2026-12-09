package cl.ipss.practicas.model.entity;

import cl.ipss.practicas.validation.Rut;
import cl.ipss.practicas.validation.RutValidator;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos comunes de toda persona del sistema (estudiante, profesor o jefe
 * directo). Herencia JOINED: cada subclase guarda sus datos propios en su
 * propia tabla, unida a persona por el mismo id.
 */
@Entity
@Table(name = "persona")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tipo_persona", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Persona extends EntidadAuditable {

	@Rut
	@Size(max = 12, message = "El RUT no puede superar los 12 caracteres")
	@Column(name = "rut", length = 12)
	private String rut;

	@NotBlank(message = "Los nombres son obligatorios")
	@Size(max = 80, message = "Los nombres no pueden superar los 80 caracteres")
	@Column(name = "nombres", nullable = false, length = 80)
	private String nombres;

	@NotBlank(message = "El apellido paterno es obligatorio")
	@Size(max = 60, message = "El apellido paterno no puede superar los 60 caracteres")
	@Column(name = "apellido_paterno", nullable = false, length = 60)
	private String apellidoPaterno;

	@Size(max = 60, message = "El apellido materno no puede superar los 60 caracteres")
	@Column(name = "apellido_materno", length = 60)
	private String apellidoMaterno;

	@NotBlank(message = "El correo electrónico es obligatorio")
	// Además del formato estándar exige un punto tras la @, igual que el CHECK de la BD
	@Email(regexp = ".+@.+\\..+", message = "El correo electrónico no es válido")
	@Size(max = 120, message = "El correo no puede superar los 120 caracteres")
	@Column(name = "email", nullable = false, length = 120)
	private String email;

	/** Mismo patrón que el CHECK ck_persona_telefono de la BD. */
	@Pattern(regexp = "^\\+?([0-9] ?){8,16}$", message = "El teléfono debe tener entre 8 y 16 dígitos (puede llevar + y un espacio entre dígitos)")
	@Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
	@Column(name = "telefono", length = 20)
	private String telefono;

	/**
	 * Indica si esta clase de persona debe tener RUT. Por defecto sí; el jefe
	 * directo lo sobrescribe porque puede no tenerlo.
	 */
	protected boolean requiereRut() {
		return true;
	}

	/** Regla "RUT obligatorio salvo jefe directo" (igual que ck_persona_rut_oblig). */
	@Transient
	@AssertTrue(message = "El RUT es obligatorio")
	public boolean isRutObligatorioCumplido() {
		return !requiereRut() || rut != null;
	}

	/** Primer nombre y apellido paterno, para saludos y encabezados (ej. "Valentina Soto"). */
	@Transient
	public String getNombreCorto() {
		String primerNombre = (nombres == null || nombres.isBlank()) ? "" : nombres.trim().split("\\s+")[0];
		String apellido = apellidoPaterno == null ? "" : apellidoPaterno.trim();
		return (primerNombre + " " + apellido).trim();
	}

	@Transient
	public String getNombreCompleto() {
		StringBuilder sb = new StringBuilder();
		for (String parte : new String[] { nombres, apellidoPaterno, apellidoMaterno }) {
			if (parte != null && !parte.isBlank()) {
				if (sb.length() > 0) {
					sb.append(' ');
				}
				sb.append(parte.trim());
			}
		}
		return sb.toString();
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
		this.nombres = nombres;
	}

	public String getApellidoPaterno() {
		return apellidoPaterno;
	}

	public void setApellidoPaterno(String apellidoPaterno) {
		this.apellidoPaterno = apellidoPaterno;
	}

	public String getApellidoMaterno() {
		return apellidoMaterno;
	}

	public void setApellidoMaterno(String apellidoMaterno) {
		this.apellidoMaterno = apellidoMaterno;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = telefono;
	}
}
