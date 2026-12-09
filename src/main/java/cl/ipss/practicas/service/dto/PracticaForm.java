package cl.ipss.practicas.service.dto;

import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.validation.ConRangoFechas;
import cl.ipss.practicas.validation.FechasPracticaValidas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

/**
 * Datos del formulario de práctica. Para un estudiante, estudianteId y estado se ignoran:
 * el servicio fuerza el suyo y PLANIFICADA. La versión sirve para el bloqueo optimista al editar.
 */
@FechasPracticaValidas
public class PracticaForm implements ConRangoFechas {

	private Long estudianteId;

	@NotNull(message = "La empresa es obligatoria")
	private Long empresaId;

	@NotNull(message = "El jefe directo es obligatorio")
	private Long jefeDirectoId;

	@NotNull(message = "El profesor supervisor es obligatorio")
	private Long profesorId;

	@NotNull(message = "La fecha de inicio es obligatoria")
	@DateTimeFormat(iso = ISO.DATE) // formato de <input type="date"> (aaaa-mm-dd)
	private LocalDate fechaInicio;

	@NotNull(message = "La fecha de término es obligatoria")
	@DateTimeFormat(iso = ISO.DATE)
	private LocalDate fechaTermino;

	@NotBlank(message = "La descripción de actividades es obligatoria")
	@Size(min = 10, max = 2000, message = "La descripción debe tener entre 10 y 2000 caracteres")
	private String descripcionActividades;

	private EstadoPractica estado;

	@Size(max = 1000, message = "Las observaciones no pueden superar los 1000 caracteres")
	private String observaciones;

	private Long version;

	public Long getEstudianteId() {
		return estudianteId;
	}

	public void setEstudianteId(Long estudianteId) {
		this.estudianteId = estudianteId;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}

	public Long getJefeDirectoId() {
		return jefeDirectoId;
	}

	public void setJefeDirectoId(Long jefeDirectoId) {
		this.jefeDirectoId = jefeDirectoId;
	}

	public Long getProfesorId() {
		return profesorId;
	}

	public void setProfesorId(Long profesorId) {
		this.profesorId = profesorId;
	}

	public LocalDate getFechaInicio() {
		return fechaInicio;
	}

	public void setFechaInicio(LocalDate fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	public LocalDate getFechaTermino() {
		return fechaTermino;
	}

	public void setFechaTermino(LocalDate fechaTermino) {
		this.fechaTermino = fechaTermino;
	}

	public String getDescripcionActividades() {
		return descripcionActividades;
	}

	public void setDescripcionActividades(String descripcionActividades) {
		this.descripcionActividades = Textos.recortar(descripcionActividades);
	}

	public EstadoPractica getEstado() {
		return estado;
	}

	public void setEstado(EstadoPractica estado) {
		this.estado = estado;
	}

	public String getObservaciones() {
		return observaciones;
	}

	public void setObservaciones(String observaciones) {
		this.observaciones = Textos.vacioANulo(observaciones);
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(Long version) {
		this.version = version;
	}

	/** Carga el formulario con los datos de una práctica (para editarla). */
	public static PracticaForm desde(Practica practica) {
		PracticaForm form = new PracticaForm();
		form.setEstudianteId(practica.getEstudiante().getId());
		form.setEmpresaId(practica.getEmpresa().getId());
		form.setJefeDirectoId(practica.getJefeDirecto().getId());
		form.setProfesorId(practica.getProfesor().getId());
		form.setFechaInicio(practica.getFechaInicio());
		form.setFechaTermino(practica.getFechaTermino());
		form.setDescripcionActividades(practica.getDescripcionActividades());
		form.setEstado(practica.getEstado());
		form.setObservaciones(practica.getObservaciones());
		form.setVersion(practica.getVersion());
		return form;
	}
}
