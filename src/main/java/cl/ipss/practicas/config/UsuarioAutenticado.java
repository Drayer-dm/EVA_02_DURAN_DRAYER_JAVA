package cl.ipss.practicas.config;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import cl.ipss.practicas.model.enums.Rol;

/**
 * Principal propio que queda en la sesión. Guarda solo ids y textos, nunca
 * entidades JPA (así la sesión es serializable y no arrastra objetos de
 * Hibernate). El hash de la clave se borra al terminar el login.
 */
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer, Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private final Long usuarioId;
	private final Long personaId;
	private final String username;
	private final Rol rol;
	private final String nombreCompleto;
	private final String nombreCorto;
	private final boolean activo;
	private String passwordHash;

	public UsuarioAutenticado(Long usuarioId, Long personaId, String username, String passwordHash, Rol rol,
			String nombreCompleto, boolean activo) {
		this(usuarioId, personaId, username, passwordHash, rol, nombreCompleto, nombreCompleto, activo);
	}

	/**
	 * @param nombreCorto nombre para mostrar en la interfaz (primer nombre y apellido)
	 */
	public UsuarioAutenticado(Long usuarioId, Long personaId, String username, String passwordHash, Rol rol,
			String nombreCompleto, String nombreCorto, boolean activo) {
		this.nombreCorto = nombreCorto;
		this.usuarioId = usuarioId;
		this.personaId = personaId;
		this.username = username;
		this.passwordHash = passwordHash;
		this.rol = rol;
		this.nombreCompleto = nombreCompleto;
		this.activo = activo;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public Long getPersonaId() {
		return personaId;
	}

	public Rol getRol() {
		return rol;
	}

	public String getNombreCompleto() {
		return nombreCompleto;
	}

	/** Nombre para saludos y encabezados (ej. "Valentina Soto"). */
	public String getNombreCorto() {
		return nombreCorto;
	}

	/** Iniciales para el avatar (ej. "VS"); máximo dos letras. */
	public String getIniciales() {
		if (nombreCorto == null || nombreCorto.isBlank()) {
			return "?";
		}
		StringBuilder iniciales = new StringBuilder();
		for (String parte : nombreCorto.trim().split("\\s+")) {
			if (iniciales.length() < 2 && !parte.isEmpty()) {
				iniciales.appendCodePoint(Character.toUpperCase(parte.codePointAt(0)));
			}
		}
		return iniciales.toString();
	}

	public boolean esProfesor() {
		return rol == Rol.PROFESOR;
	}

	public boolean esEstudiante() {
		return rol == Rol.ESTUDIANTE;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return username;
	}

	/** Un usuario con activo = false no puede iniciar sesión. */
	@Override
	public boolean isEnabled() {
		return activo;
	}

	@Override
	public void eraseCredentials() {
		this.passwordHash = null;
	}

	// Igualdad por nombre de usuario: así Spring Security reconoce la misma sesión
	@Override
	public boolean equals(Object otro) {
		return otro instanceof UsuarioAutenticado u && Objects.equals(username, u.username);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(username);
	}

	/** No incluye el hash de la clave. */
	@Override
	public String toString() {
		return "UsuarioAutenticado[usuario=" + username + ", rol=" + rol + "]";
	}
}
