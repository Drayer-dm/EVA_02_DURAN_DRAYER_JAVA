package cl.ipss.practicas.service;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Carrera;
import cl.ipss.practicas.repository.CarreraRepository;

/**
 * Consulta de carreras.
 */
@Service
@PreAuthorize("hasAnyRole('ESTUDIANTE','PROFESOR')")
public class CarreraService {

	private final CarreraRepository carreras;

	public CarreraService(CarreraRepository carreras) {
		this.carreras = carreras;
	}

	/** Carreras activas, ordenadas por nombre. */
	@Transactional(readOnly = true)
	public List<Carrera> listar() {
		return carreras.findByActivaTrueOrderByNombreAsc();
	}
}
