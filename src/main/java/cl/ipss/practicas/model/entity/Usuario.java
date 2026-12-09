package cl.ipss.practicas.model.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import cl.ipss.practicas.model.enums.Rol;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Credenciales de acceso de un estudiante o profesor. Solo guarda el hash de
 * la clave, nunca la clave en texto plano.
 */
@Entity
@Table(name = "usuario")
public class Usuario extends EntidadAuditable {

	@NotBlank(message = "El nombre de usuario es obligatorio")
	@Size(max = 50, message = "El nombre de usuario no puede superar los 50 caracteres")
	@Column(name = "username", nullable = false, length = 50)
	private String username;

	@NotBlank(message = "El hash de la clave es obligatorio")
	@Size(max = 255, message = "El hash de la clave no puede superar los 255 caracteres")
	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@NotNull(message = "El rol es obligatorio")
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "rol", nullable = false, length = 20)
	private Rol rol;

	/** Se inicializa en Java porque el DEFAULT de la BD no se aplica con JPA. */
	@Column(name = "activo", nullable = false)
	private boolean activo = true;

	/**
	 * En la BD hay una FK compuesta (persona_id, rol) que obliga a que el rol
	 * coincida con el tipo de persona; JPA solo mapea persona_id.
	 */
	@NotNull(message = "La persona es obligatoria")
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "persona_id", nullable = false)
	private Persona persona;

	@Column(name = "ultimo_acceso")
	private LocalDateTime ultimoAcceso;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public Rol getRol() {
		return rol;
	}

	public void setRol(Rol rol) {
		this.rol = rol;
	}

	public boolean isActivo() {
		return activo;
	}

	public void setActivo(boolean activo) {
		this.activo = activo;
	}

	public Persona getPersona() {
		return persona;
	}

	public void setPersona(Persona persona) {
		this.persona = persona;
	}

	public LocalDateTime getUltimoAcceso() {
		return ultimoAcceso;
	}

	public void setUltimoAcceso(LocalDateTime ultimoAcceso) {
		this.ultimoAcceso = ultimoAcceso;
	}
}
