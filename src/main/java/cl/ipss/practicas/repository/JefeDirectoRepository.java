package cl.ipss.practicas.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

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

	/** Todos los jefes con su empresa ya cargada, en una sola consulta (sin N+1). */
	@Query("select j from JefeDirecto j join fetch j.empresa order by j.apellidoPaterno, j.nombres")
	List<JefeDirecto> findAllConEmpresa();

	/** Cantidad de jefes por empresa, en una sola consulta; las empresas sin jefes no aparecen. */
	@Query("select new cl.ipss.practicas.repository.JefeDirectoRepository$ConteoPorEmpresa(j.empresa.id, count(j)) "
			+ "from JefeDirecto j group by j.empresa.id")
	List<ConteoPorEmpresa> contarPorEmpresa();

	/** Resultado de {@link #contarPorEmpresa()}. */
	record ConteoPorEmpresa(Long empresaId, Long cantidad) {
	}
}
