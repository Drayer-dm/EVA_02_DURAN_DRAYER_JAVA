package cl.ipss.practicas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;

/**
 * Profesor que supervisa las prácticas desde el colegio.
 */
@Entity
@Table(name = "profesor")
@DiscriminatorValue("PROFESOR")
@PrimaryKeyJoinColumn(name = "id")
public class Profesor extends Persona {

	@Size(max = 120, message = "La especialidad no puede superar los 120 caracteres")
	@Column(name = "especialidad", length = 120)
	private String especialidad;

	@Size(max = 120, message = "El departamento no puede superar los 120 caracteres")
	@Column(name = "departamento", length = 120)
	private String departamento;

	public String getEspecialidad() {
		return especialidad;
	}

	public void setEspecialidad(String especialidad) {
		this.especialidad = especialidad;
	}

	public String getDepartamento() {
		return departamento;
	}

	public void setDepartamento(String departamento) {
		this.departamento = departamento;
	}
}
