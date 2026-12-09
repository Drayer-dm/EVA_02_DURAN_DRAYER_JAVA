package cl.ipss.practicas.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.config.UsuarioActual;
import cl.ipss.practicas.config.UsuarioAutenticado;
import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.exception.RecursoNoEncontradoException;
import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.service.bitacora.BitacoraPublicador;
import cl.ipss.practicas.service.dto.MisDatosForm;

/**
 * Consulta de estudiantes y edición del perfil propio del estudiante.
 *
 * <p>Los datos personales no se guardan en la bitácora de Mongo (no se pueden
 * borrar ni corregir allí, Ley 21.719): solo se registra qué campos cambiaron.</p>
 */
@Service
@PreAuthorize("hasAnyRole('ESTUDIANTE','PROFESOR')")
@Validated // valida los formularios también aquí (defensa en profundidad), no solo en el controlador
public class EstudianteService {

	private final EstudianteRepository estudiantes;
	private final BitacoraPublicador bitacora;

	public EstudianteService(EstudianteRepository estudiantes, BitacoraPublicador bitacora) {
		this.estudiantes = estudiantes;
		this.bitacora = bitacora;
	}

	/** Lista para los combos del profesor. Los datos personales de todos los estudiantes son solo suyos. */
	@Transactional(readOnly = true)
	@PreAuthorize("hasRole('PROFESOR')")
	public List<Estudiante> listar() {
		return estudiantes.findAllByOrderByApellidoPaternoAscNombresAsc();
	}

	/** Perfil del estudiante que inició sesión. */
	@Transactional(readOnly = true)
	@PreAuthorize("hasRole('ESTUDIANTE')")
	public Estudiante miPerfil() {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		// Con la carrera cargada: open-in-view está desactivado
		return estudiantes.buscarConCarreraPorId(usuario.getPersonaId())
				.orElseThrow(() -> new RecursoNoEncontradoException("No se encontró su perfil de estudiante."));
	}

	/** Cambia teléfono y dirección. Siempre sobre el registro del propio usuario: no se recibe ningún id. */
	@Transactional
	@PreAuthorize("hasRole('ESTUDIANTE')")
	public Estudiante actualizarMisDatos(@Valid @NotNull MisDatosForm form) {
		Estudiante estudiante = miPerfil();
		// El formulario ya viene recortado y con los vacíos en null
		List<String> camposModificados = new ArrayList<>();
		if (!Objects.equals(estudiante.getTelefono(), form.getTelefono())) {
			camposModificados.add("telefono");
		}
		if (!Objects.equals(estudiante.getDireccion(), form.getDireccion())) {
			camposModificados.add("direccion");
		}
		estudiante.setTelefono(form.getTelefono());
		estudiante.setDireccion(form.getDireccion());
		try {
			estudiantes.saveAndFlush(estudiante);
		} catch (ObjectOptimisticLockingFailureException e) {
			throw new ConflictoEdicionException(
					"Sus datos fueron modificados por otra persona mientras los editaba. Recargue y vuelva a intentarlo.");
		} catch (DataIntegrityViolationException e) {
			throw TraductorErroresBd.traducir(e);
		}
		if (!camposModificados.isEmpty()) {
			// Solo los nombres de los campos, nunca los valores
			Map<String, Object> despues = new LinkedHashMap<>();
			despues.put("camposModificados", camposModificados);
			bitacora.registrar("Estudiante", estudiante.getId(), Operacion.ACTUALIZAR, null, despues);
		}
		return estudiante;
	}
}
