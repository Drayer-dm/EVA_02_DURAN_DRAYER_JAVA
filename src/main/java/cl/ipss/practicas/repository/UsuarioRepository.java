package cl.ipss.practicas.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Usuario;

/**
 * Acceso a los usuarios del sistema.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	/** Busca por nombre de usuario trayendo la persona, para el inicio de sesión. */
	@EntityGraph(attributePaths = "persona")
	Optional<Usuario> findByUsername(String username);

	boolean existsByUsername(String username);

	boolean existsByPersonaId(Long personaId);

	/**
	 * Anota el último acceso con un UPDATE directo: no sube la columna version ni toca
	 * los campos de auditoría, así dos logins simultáneos no chocan por bloqueo optimista.
	 */
	@Transactional
	@Modifying
	@Query("update Usuario u set u.ultimoAcceso = :ahora where u.id = :id")
	int registrarAcceso(@Param("id") Long id, @Param("ahora") LocalDateTime ahora);
}
