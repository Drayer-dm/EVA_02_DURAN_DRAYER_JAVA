package cl.ipss.practicas.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.enums.EstadoPractica;

/**
 * Acceso a las prácticas. Como open-in-view está desactivado, todas las
 * consultas traen de una vez las relaciones que usa la vista.
 */
public interface PracticaRepository extends JpaRepository<Practica, Long> {

	@EntityGraph(attributePaths = { "estudiante", "estudiante.carrera", "empresa", "jefeDirecto", "profesor" })
	@Query("select p from Practica p order by p.fechaInicio desc, p.id desc")
	List<Practica> listarConDetalle();

	@EntityGraph(attributePaths = { "estudiante", "estudiante.carrera", "empresa", "jefeDirecto", "profesor" })
	@Query("select p from Practica p where p.estudiante.id = :estudianteId order by p.fechaInicio desc, p.id desc")
	List<Practica> listarPorEstudianteConDetalle(@Param("estudianteId") Long estudianteId);

	@EntityGraph(attributePaths = { "estudiante", "estudiante.carrera", "empresa", "jefeDirecto", "profesor" })
	@Query("select p from Practica p where p.id = :id")
	Optional<Practica> buscarPorIdConDetalle(@Param("id") Long id);

	@EntityGraph(attributePaths = { "estudiante", "estudiante.carrera", "empresa", "jefeDirecto", "profesor" })
	@Query("select p from Practica p where p.estado = :estado order by p.fechaInicio desc, p.id desc")
	List<Practica> listarPorEstadoConDetalle(@Param("estado") EstadoPractica estado);

	/**
	 * Indica si el estudiante ya tiene una práctica (que no esté cancelada) cuyas
	 * fechas se cruzan con el rango dado. Las fechas son inclusivas. Para ignorar una
	 * práctica (al actualizar) se pasa su id en excluirId; al crear se pasa 0.
	 */
	@Query("select count(p) > 0 from Practica p where p.estudiante.id = :estudianteId"
			+ " and p.estado <> :cancelada and p.id <> :excluirId"
			+ " and p.fechaInicio <= :termino and p.fechaTermino >= :inicio")
	boolean existeSolape(@Param("estudianteId") Long estudianteId, @Param("inicio") LocalDate inicio,
			@Param("termino") LocalDate termino, @Param("excluirId") Long excluirId,
			@Param("cancelada") EstadoPractica cancelada);
}
