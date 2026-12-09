package cl.ipss.practicas.model.entity;

import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;

/**
 * Clase base de las entidades principales: id, columnas de auditoría
 * (quién y cuándo creó/modificó) y versión para bloqueo optimista.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class EntidadAuditable {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@CreatedDate
	@Column(name = "creado_en", nullable = false, updatable = false)
	private LocalDateTime creadoEn;

	@CreatedBy
	@Column(name = "creado_por", length = 100, updatable = false)
	private String creadoPor;

	@LastModifiedDate
	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	@LastModifiedBy
	@Column(name = "modificado_por", length = 100)
	private String modificadoPor;

	/** Bloqueo optimista: evita que dos usuarios se pisen los cambios. */
	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	public Long getId() {
		return id;
	}

	public LocalDateTime getCreadoEn() {
		return creadoEn;
	}

	public String getCreadoPor() {
		return creadoPor;
	}

	public LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	public String getModificadoPor() {
		return modificadoPor;
	}

	public Long getVersion() {
		return version;
	}
}
