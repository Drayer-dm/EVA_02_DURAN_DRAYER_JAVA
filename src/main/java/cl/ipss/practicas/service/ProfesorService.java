package cl.ipss.practicas.service;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Profesor;
import cl.ipss.practicas.repository.ProfesorRepository;

/**
 * Consulta de profesores supervisores (para elegirlos al registrar una práctica).
 */
@Service
@PreAuthorize("hasAnyRole('ESTUDIANTE','PROFESOR')")
public class ProfesorService {

	private final ProfesorRepository profesores;

	public ProfesorService(ProfesorRepository profesores) {
		this.profesores = profesores;
	}

	@Transactional(readOnly = true)
	public List<Profesor> listar() {
		return profesores.findAllByOrderByApellidoPaternoAscNombresAsc();
	}
}
