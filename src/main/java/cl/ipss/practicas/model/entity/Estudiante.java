package cl.ipss.practicas.model.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * Estudiante que realiza una práctica. La columna tipo_persona de su tabla no
 * se mapea: la llena el DEFAULT de la BD.
 */
@Entity
@Table(name = "estudiante")
@DiscriminatorValue("ESTUDIANTE")
@PrimaryKeyJoinColumn(name = "id")
public class Estudiante extends Persona {

	@NotNull(message = "La carrera es obligatoria")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "carrera_id", nullable = false)
	private Carrera carrera;

	@Past(message = "La fecha de nacimiento debe ser anterior a hoy")
	@Column(name = "fecha_nacimiento")
	private LocalDate fechaNacimiento;

	@Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
	@Column(name = "direccion", length = 200)
	private String direccion;

	@Min(value = 2000, message = "El año de egreso debe estar entre 2000 y 2100")
	@Max(value = 2100, message = "El año de egreso debe estar entre 2000 y 2100")
	@Column(name = "anio_egreso")
	private Integer anioEgreso;

	public Carrera getCarrera() {
		return carrera;
	}

	public void setCarrera(Carrera carrera) {
		this.carrera = carrera;
	}

	public LocalDate getFechaNacimiento() {
		return fechaNacimiento;
	}

	public void setFechaNacimiento(LocalDate fechaNacimiento) {
		this.fechaNacimiento = fechaNacimiento;
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = direccion;
	}

	public Integer getAnioEgreso() {
		return anioEgreso;
	}

	public void setAnioEgreso(Integer anioEgreso) {
		this.anioEgreso = anioEgreso;
	}
}
