package cl.ipss.practicas.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.entity.Empresa;

/**
 * Acceso a las empresas.
 */
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

	Optional<Empresa> findByRut(String rut);

	boolean existsByRut(String rut);

	List<Empresa> findAllByOrderByRazonSocialAsc();
}
