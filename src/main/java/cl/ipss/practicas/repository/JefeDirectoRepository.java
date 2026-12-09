package cl.ipss.practicas.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.entity.JefeDirecto;

/**
 * Acceso a los jefes directos.
 */
public interface JefeDirectoRepository extends JpaRepository<JefeDirecto, Long> {

	/** Jefes de una empresa (para elegir el jefe al registrar una práctica). */
	@EntityGraph(attributePaths = "empresa")
	List<JefeDirecto> findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(Long empresaId);

	boolean existsByRut(String rut);

	boolean existsByEmail(String email);
}
