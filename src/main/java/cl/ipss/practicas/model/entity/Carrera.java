package cl.ipss.practicas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Carrera o especialidad técnico-profesional que cursa un estudiante.
 */
@Entity
@Table(name = "carrera")
public class Carrera extends EntidadAuditable {

	@NotBlank(message = "El código es obligatorio")
	@Size(max = 20, message = "El código no puede superar los 20 caracteres")
	@Column(name = "codigo", nullable = false, length = 20)
	private String codigo;

	@NotBlank(message = "El nombre es obligatorio")
	@Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
	@Column(name = "nombre", nullable = false, length = 120)
	private String nombre;

	/** Se inicializa en Java porque el DEFAULT de la BD no se aplica con JPA. */
	@Column(name = "activa", nullable = false)
	private boolean activa = true;

	public String getCodigo() {
		return codigo;
	}

	public void setCodigo(String codigo) {
		this.codigo = codigo;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public boolean isActiva() {
		return activa;
	}

	public void setActiva(boolean activa) {
		this.activa = activa;
	}
}
