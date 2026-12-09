package cl.ipss.practicas.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.config.UsuarioActual;
import cl.ipss.practicas.config.UsuarioAutenticado;
import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.exception.RecursoNoEncontradoException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.document.BitacoraCambio;
import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.JefeDirecto;
import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.entity.Profesor;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.JefeDirectoRepository;
import cl.ipss.practicas.repository.PracticaRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.repository.mongo.BitacoraCambioRepository;
import cl.ipss.practicas.service.bitacora.BitacoraPublicador;
import cl.ipss.practicas.service.dto.PracticaForm;

/**
 * Casos de uso de las prácticas profesionales. El profesor ve y edita todo;
 * el estudiante solo ve y crea las suyas.
 *
 * <p>Las observaciones son notas del profesor: cuando la práctica la crea un
 * estudiante se ignoran (quedan en null) aunque el formulario las traiga.</p>
 *
 * <p>Los controles de rol fallan de forma segura: si el rol no es PROFESOR ni
 * ESTUDIANTE no se hace nada y se deniega el acceso.</p>
 */
@Service
@PreAuthorize("hasAnyRole('ESTUDIANTE','PROFESOR')")
@Validated // valida los formularios también aquí (defensa en profundidad), no solo en el controlador
public class PracticaService {

	private static final String ENTIDAD = "Practica";

	private final PracticaRepository practicas;
	private final EstudianteRepository estudiantes;
	private final EmpresaRepository empresas;
	private final JefeDirectoRepository jefes;
	private final ProfesorRepository profesores;
	private final BitacoraPublicador bitacora;
	private final BitacoraCambioRepository historial;

	public PracticaService(PracticaRepository practicas, EstudianteRepository estudiantes,
			EmpresaRepository empresas, JefeDirectoRepository jefes, ProfesorRepository profesores,
			BitacoraPublicador bitacora, BitacoraCambioRepository historial) {
		this.practicas = practicas;
		this.estudiantes = estudiantes;
		this.empresas = empresas;
		this.jefes = jefes;
		this.profesores = profesores;
		this.bitacora = bitacora;
		this.historial = historial;
	}

	/** Profesor: todas las prácticas. Estudiante: solo las suyas. Filtro de estado opcional. */
	@Transactional(readOnly = true)
	public List<Practica> listar(EstadoPractica filtroEstado) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		if (usuario.esProfesor()) {
			return filtroEstado == null ? practicas.listarConDetalle()
					: practicas.listarPorEstadoConDetalle(filtroEstado);
		} else if (usuario.esEstudiante()) {
			List<Practica> propias = practicas.listarPorEstudianteConDetalle(usuario.getPersonaId());
			if (filtroEstado == null) {
				return propias;
			}
			return propias.stream().filter(p -> p.getEstado() == filtroEstado).toList();
		} else {
			throw rolNoAutorizado();
		}
	}

	/**
	 * Devuelve una práctica con su detalle. Si un estudiante pide una ajena se
	 * responde "no encontrada" (y no 403) para no revelar que existe.
	 */
	@Transactional(readOnly = true)
	public Practica obtener(Long id) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		Practica practica = practicas.buscarPorIdConDetalle(id).orElseThrow(this::noEncontrada);
		boolean esPropia = usuario.esEstudiante() && practica.getEstudiante().getId().equals(usuario.getPersonaId());
		// Falla segura: solo el profesor o el dueño la ven; cualquier otro caso responde como si no existiera
		if (!usuario.esProfesor() && !esPropia) {
			throw noEncontrada();
		}
		return practica;
	}

	/**
	 * Historial de cambios de una práctica (bitácora de MongoDB), del más reciente al más antiguo.
	 * Solo el profesor: la bitácora trae datos de todos los usuarios que tocaron el registro.
	 */
	@Transactional(readOnly = true)
	@PreAuthorize("hasRole('PROFESOR')")
	public List<BitacoraCambio> historial(Long id) {
		return historial.findByEntidadAndEntidadIdOrderByFechaDesc(ENTIDAD, id);
	}

	@Transactional
	public Practica crear(@Valid @NotNull PracticaForm form) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		Long estudianteId;
		EstadoPractica estado;
		String observaciones;
		if (usuario.esProfesor()) {
			estudianteId = form.getEstudianteId();
			estado = form.getEstado() != null ? form.getEstado() : EstadoPractica.PLANIFICADA;
			observaciones = form.getObservaciones();
		} else if (usuario.esEstudiante()) {
			// Se ignora lo que traiga el formulario: evita que un estudiante cree prácticas a nombre de otro (IDOR)
			estudianteId = usuario.getPersonaId();
			estado = EstadoPractica.PLANIFICADA;
			// Las observaciones son notas del profesor
			observaciones = null;
		} else {
			throw rolNoAutorizado();
		}
		Practica practica = new Practica();
		aplicar(practica, form, estudianteId, estado, observaciones);
		try {
			practicas.saveAndFlush(practica);
		} catch (DataIntegrityViolationException e) {
			throw TraductorErroresBd.traducir(e);
		}
		bitacora.registrar(ENTIDAD, practica.getId(), Operacion.CREAR, null, datosDe(practica));
		return practica;
	}

	@Transactional
	@PreAuthorize("hasRole('PROFESOR')")
	public Practica actualizar(Long id, @Valid @NotNull PracticaForm form) {
		Practica practica = practicas.findById(id).orElseThrow(this::noEncontrada);
		if (form.getVersion() == null) {
			throw new ReglaNegocioException("Falta la versión del registro. Vuelva a abrir la práctica.");
		}
		// Bloqueo optimista: si la versión cambió, otra persona guardó antes
		if (!form.getVersion().equals(practica.getVersion())) {
			throw conflicto();
		}
		if (form.getEstado() == null) {
			throw new ReglaNegocioException("El estado de la práctica es obligatorio.");
		}
		Map<String, Object> antes = datosDe(practica);
		aplicar(practica, form, form.getEstudianteId(), form.getEstado(), form.getObservaciones());
		try {
			practicas.saveAndFlush(practica);
		} catch (ObjectOptimisticLockingFailureException e) {
			// Alguien guardó entre la lectura y el guardado
			throw conflicto();
		} catch (DataIntegrityViolationException e) {
			throw TraductorErroresBd.traducir(e);
		}
		bitacora.registrar(ENTIDAD, practica.getId(), Operacion.ACTUALIZAR, antes, datosDe(practica));
		return practica;
	}

	@Transactional
	@PreAuthorize("hasRole('PROFESOR')")
	public void eliminar(Long id, Long version) {
		Practica practica = practicas.findById(id).orElseThrow(this::noEncontrada);
		if (version == null) {
			throw new ReglaNegocioException("Falta la versión del registro. Vuelva a abrir la práctica.");
		}
		// Bloqueo optimista: no se borra una práctica que otra persona modificó después de abrirla
		if (!version.equals(practica.getVersion())) {
			throw conflicto();
		}
		Map<String, Object> antes = datosDe(practica);
		try {
			practicas.delete(practica);
			practicas.flush();
		} catch (ObjectOptimisticLockingFailureException e) {
			throw conflicto();
		} catch (DataIntegrityViolationException e) {
			throw TraductorErroresBd.traducir(e);
		}
		bitacora.registrar(ENTIDAD, id, Operacion.ELIMINAR, antes, null);
	}

	/** Valida las reglas de negocio y copia el formulario a la práctica. */
	private void aplicar(Practica practica, PracticaForm form, Long estudianteId, EstadoPractica estado,
			String observaciones) {
		if (estudianteId == null) {
			throw new ReglaNegocioException("Debe seleccionar un estudiante.");
		}
		if (form.getEmpresaId() == null || form.getJefeDirectoId() == null || form.getProfesorId() == null) {
			throw new ReglaNegocioException("Debe seleccionar empresa, jefe directo y profesor supervisor.");
		}
		// Bloquea la fila del estudiante hasta el fin de la transacción: dos altas simultáneas del
		// mismo estudiante se serializan y la comprobación de solape ve la práctica de la otra
		Estudiante estudiante = estudiantes.buscarParaActualizarPorId(estudianteId)
				.orElseThrow(() -> new RecursoNoEncontradoException("El estudiante seleccionado no existe."));
		Empresa empresa = empresas.findById(form.getEmpresaId())
				.orElseThrow(() -> new RecursoNoEncontradoException("La empresa seleccionada no existe."));
		JefeDirecto jefe = jefes.findById(form.getJefeDirectoId())
				.orElseThrow(() -> new RecursoNoEncontradoException("El jefe directo seleccionado no existe."));
		Profesor profesor = profesores.findById(form.getProfesorId())
				.orElseThrow(() -> new RecursoNoEncontradoException("El profesor seleccionado no existe."));

		// Regla 1: el jefe debe trabajar en la empresa elegida (la BD lo exige con una FK compuesta)
		if (!jefe.getEmpresa().getId().equals(empresa.getId())) {
			throw new ReglaNegocioException("El jefe directo seleccionado no pertenece a la empresa elegida.");
		}
		// Regla 2: coincide con ck_practica_fechas; se revisa aquí para dar un mensaje claro
		if (form.getFechaInicio() == null || form.getFechaTermino() == null) {
			throw new ReglaNegocioException("Las fechas de inicio y término son obligatorias.");
		}
		if (!form.getFechaTermino().isAfter(form.getFechaInicio())) {
			throw new ReglaNegocioException("La fecha de término debe ser posterior a la fecha de inicio.");
		}
		// La BD exige 10 caracteres sin contar los espacios de los extremos
		String descripcion = form.getDescripcionActividades() == null ? "" : form.getDescripcionActividades().trim();
		if (descripcion.length() < 10) {
			throw new ReglaNegocioException("La descripción de actividades debe tener al menos 10 caracteres.");
		}
		// Regla 3: sin solapes con otras prácticas del estudiante (las canceladas no cuentan).
		// Id 0 como "excluir" al crear: ningún registro real tiene ese id.
		if (estado != EstadoPractica.CANCELADA) {
			Long propia = practica.getId() == null ? 0L : practica.getId();
			if (practicas.existeSolape(estudianteId, form.getFechaInicio(), form.getFechaTermino(), propia,
					EstadoPractica.CANCELADA)) {
				throw new ReglaNegocioException(
						"El estudiante ya tiene otra práctica que se cruza con esas fechas.");
			}
		}

		practica.setEstudiante(estudiante);
		practica.setEmpresa(empresa);
		practica.setJefeDirecto(jefe);
		practica.setProfesor(profesor);
		practica.setFechaInicio(form.getFechaInicio());
		practica.setFechaTermino(form.getFechaTermino());
		practica.setDescripcionActividades(descripcion);
		practica.setEstado(estado);
		// El formulario ya viene recortado y con los vacíos en null
		practica.setObservaciones(observaciones);
	}

	/** Solo campos de negocio para la bitácora: ids de relaciones, fechas ISO, estado y textos. */
	private Map<String, Object> datosDe(Practica p) {
		Map<String, Object> datos = new LinkedHashMap<>();
		datos.put("estudianteId", p.getEstudiante().getId());
		datos.put("empresaId", p.getEmpresa().getId());
		datos.put("jefeDirectoId", p.getJefeDirecto().getId());
		datos.put("profesorId", p.getProfesor().getId());
		datos.put("fechaInicio", p.getFechaInicio().toString());
		datos.put("fechaTermino", p.getFechaTermino().toString());
		datos.put("descripcionActividades", p.getDescripcionActividades());
		datos.put("estado", p.getEstado().name());
		datos.put("observaciones", p.getObservaciones());
		return datos;
	}

	private AccessDeniedException rolNoAutorizado() {
		return new AccessDeniedException("El rol del usuario no permite esta operación.");
	}

	private RecursoNoEncontradoException noEncontrada() {
		return new RecursoNoEncontradoException("La práctica no existe.");
	}

	private ConflictoEdicionException conflicto() {
		return new ConflictoEdicionException(
				"La práctica fue modificada por otra persona mientras la editaba. Recargue y vuelva a intentarlo.");
	}
}
