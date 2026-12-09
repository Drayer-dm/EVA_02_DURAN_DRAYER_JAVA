package cl.ipss.practicas.model.entity;

import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;
import org.hibernate.type.SqlTypes;

import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.validation.ConRangoFechas;
import cl.ipss.practicas.validation.FechasPracticaValidas;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Práctica profesional de un estudiante en una empresa. Es la única entidad
 * con historial completo de cambios (Envers, tabla practica_aud).
 *
 * <p>Solo se audita lo declarado aquí: las columnas de auditoría y la versión
 * de {@link EntidadAuditable} no existen en practica_aud.
 */
@Entity
@Table(name = "practica")
@Audited
@FechasPracticaValidas
public class Practica extends EntidadAuditable implements ConRangoFechas {

	/* Las relaciones apuntan a entidades que no se auditan: Envers solo guarda el id. */

	@NotNull(message = "El estudiante es obligatorio")
	@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "estudiante_id", nullable = false)
	private Estudiante estudiante;

	@NotNull(message = "La empresa es obligatoria")
	@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "empresa_id", nullable = false)
	private Empresa empresa;

	/** La BD exige (con una FK compuesta) que el jefe trabaje en la misma empresa de la práctica. */
	@NotNull(message = "El jefe directo es obligatorio")
	@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "jefe_directo_id", nullable = false)
	private JefeDirecto jefeDirecto;

	@NotNull(message = "El profesor supervisor es obligatorio")
	@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "profesor_id", nullable = false)
	private Profesor profesor;

	@NotNull(message = "La fecha de inicio es obligatoria")
	@Column(name = "fecha_inicio", nullable = false)
	private LocalDate fechaInicio;

	@NotNull(message = "La fecha de término es obligatoria")
	@Column(name = "fecha_termino", nullable = false)
	private LocalDate fechaTermino;

	/** La BD exige al menos 10 caracteres (sin contar espacios de los extremos). */
	@NotBlank(message = "La descripción de actividades es obligatoria")
	@Size(min = 10, max = 2000, message = "La descripción debe tener entre 10 y 2000 caracteres")
	@Column(name = "descripcion_actividades", nullable = false, length = 2000)
	private String descripcionActividades;

	/** Se inicializa en Java porque el DEFAULT de la BD no se aplica con JPA. */
	@NotNull(message = "El estado es obligatorio")
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "estado", nullable = false, length = 20)
	private EstadoPractica estado = EstadoPractica.PLANIFICADA;

	@Size(max = 1000, message = "Las observaciones no pueden superar los 1000 caracteres")
	@Column(name = "observaciones", length = 1000)
	private String observaciones;

	public Estudiante getEstudiante() {
		return estudiante;
	}

	public void setEstudiante(Estudiante estudiante) {
		this.estudiante = estudiante;
	}

	public Empresa getEmpresa() {
		return empresa;
	}

	public void setEmpresa(Empresa empresa) {
		this.empresa = empresa;
	}

	public JefeDirecto getJefeDirecto() {
		return jefeDirecto;
	}

	public void setJefeDirecto(JefeDirecto jefeDirecto) {
		this.jefeDirecto = jefeDirecto;
	}

	public Profesor getProfesor() {
		return profesor;
	}

	public void setProfesor(Profesor profesor) {
		this.profesor = profesor;
	}

	@Override
	public LocalDate getFechaInicio() {
		return fechaInicio;
	}

	public void setFechaInicio(LocalDate fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	@Override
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
		this.descripcionActividades = descripcionActividades;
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
		this.observaciones = observaciones;
	}
}
