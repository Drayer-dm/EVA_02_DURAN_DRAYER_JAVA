package cl.ipss.practicas.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.ipss.practicas.model.entity.Estudiante;
import jakarta.persistence.LockModeType;

/**
 * Acceso a los estudiantes. Trae la carrera porque la vista la muestra.
 */
public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {

	@EntityGraph(attributePaths = "carrera")
	List<Estudiante> findAllByOrderByApellidoPaternoAscNombresAsc();

	@EntityGraph(attributePaths = "carrera")
	Optional<Estudiante> findByRut(String rut);

	/** Perfil con la carrera ya cargada (open-in-view está desactivado). */
	@EntityGraph(attributePaths = "carrera")
	@Query("select e from Estudiante e where e.id = :id")
	Optional<Estudiante> buscarConCarreraPorId(@Param("id") Long id);

	/**
	 * Busca al estudiante bloqueando su fila hasta el fin de la transacción
	 * (SELECT ... FOR UPDATE). Sirve para serializar las altas de prácticas del
	 * mismo estudiante y que la comprobación de solape no se salte con peticiones simultáneas.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select e from Estudiante e where e.id = :id")
	Optional<Estudiante> buscarParaActualizarPorId(@Param("id") Long id);

	boolean existsByRut(String rut);

	boolean existsByEmail(String email);
}
