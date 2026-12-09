package cl.ipss.practicas.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.entity.Carrera;

/**
 * Acceso a las carreras.
 */
public interface CarreraRepository extends JpaRepository<Carrera, Long> {

	Optional<Carrera> findByCodigo(String codigo);

	boolean existsByCodigo(String codigo);

	boolean existsByNombre(String nombre);

	/** Carreras activas para llenar listas desplegables. */
	List<Carrera> findByActivaTrueOrderByNombreAsc();
}
