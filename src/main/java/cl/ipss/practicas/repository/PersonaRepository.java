package cl.ipss.practicas.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.entity.Persona;

/**
 * Acceso a cualquier tipo de persona. Sirve para comprobar que el RUT y el
 * correo no estén repetidos entre todos los tipos (son únicos en la tabla persona).
 */
public interface PersonaRepository extends JpaRepository<Persona, Long> {

	boolean existsByRut(String rut);

	boolean existsByEmail(String email);
}
