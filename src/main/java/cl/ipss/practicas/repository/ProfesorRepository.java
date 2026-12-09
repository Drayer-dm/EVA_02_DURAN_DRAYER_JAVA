package cl.ipss.practicas.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.entity.Profesor;

/**
 * Acceso a los profesores supervisores.
 */
public interface ProfesorRepository extends JpaRepository<Profesor, Long> {

	List<Profesor> findAllByOrderByApellidoPaternoAscNombresAsc();

	Optional<Profesor> findByRut(String rut);

	boolean existsByRut(String rut);

	boolean existsByEmail(String email);
}
