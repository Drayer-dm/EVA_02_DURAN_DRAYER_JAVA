package cl.ipss.practicas.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.exception.RecursoNoEncontradoException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.model.entity.JefeDirecto;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.repository.JefeDirectoRepository;
import cl.ipss.practicas.repository.PersonaRepository;
import cl.ipss.practicas.service.bitacora.BitacoraPublicador;
import cl.ipss.practicas.service.dto.JefeDirectoForm;
import cl.ipss.practicas.validation.RutValidator;

/**
 * Consulta y registro de jefes directos (disponible para estudiantes y profesores).
 *
 * <p>Riesgo aceptado: como el estudiante debe poder registrar a su jefe directo, el
 * rechazo por RUT o correo repetido permite saber si una persona ya está registrada.
 * Se mitiga con un mensaje genérico (no dice si fue el RUT o el correo) y no
 * se devuelven datos de la persona existente.</p>
 *
 * <p>En la bitácora solo se guardan el id de la empresa y el cargo; los datos personales
 * del jefe (nombre, RUT, correo, teléfono) no se copian a Mongo.</p>
 */
@Service
@PreAuthorize("hasAnyRole('ESTUDIANTE','PROFESOR')")
@Validated // valida los formularios también aquí (defensa en profundidad), no solo en el controlador
public class JefeDirectoService {

	private static final String MENSAJE_PERSONA_DUPLICADA = "Ya existe una persona registrada con esos datos";

	private final JefeDirectoRepository jefes;
	private final EmpresaRepository empresas;
	private final PersonaRepository personas;
	private final BitacoraPublicador bitacora;

	public JefeDirectoService(JefeDirectoRepository jefes, EmpresaRepository empresas, PersonaRepository personas,
			BitacoraPublicador bitacora) {
		this.jefes = jefes;
		this.empresas = empresas;
		this.personas = personas;
		this.bitacora = bitacora;
	}

	@Transactional(readOnly = true)
	public List<JefeDirecto> listarPorEmpresa(Long empresaId) {
		return jefes.findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(empresaId);
	}

	/** Todos los jefes con su empresa cargada (una sola consulta), para armar combos. */
	@Transactional(readOnly = true)
	public List<JefeDirecto> listarTodosConEmpresa() {
		return jefes.findAllConEmpresa();
	}

	/** Cantidad de jefes por id de empresa (una sola consulta); sin entrada = cero jefes. */
	@Transactional(readOnly = true)
	public Map<Long, Long> contarPorEmpresa() {
		Map<Long, Long> conteos = new HashMap<>();
		jefes.contarPorEmpresa().forEach(c -> conteos.put(c.empresaId(), c.cantidad()));
		return conteos;
	}

	@Transactional
	public JefeDirecto crear(@Valid @NotNull JefeDirectoForm form) {
		Empresa empresa = empresas.findById(form.getEmpresaId())
				.orElseThrow(() -> new RecursoNoEncontradoException("La empresa seleccionada no existe."));
		String rut = RutValidator.normalizar(form.getRut());
		// RUT y correo son únicos entre todas las personas (tabla persona), no solo entre jefes
		if ((rut != null && personas.existsByRut(rut)) || personas.existsByEmail(form.getEmail())) {
			throw new ReglaNegocioException(MENSAJE_PERSONA_DUPLICADA);
		}
		JefeDirecto jefe = new JefeDirecto();
		jefe.setEmpresa(empresa);
		jefe.setRut(rut);
		// El formulario ya viene recortado y con los opcionales vacíos en null
		jefe.setNombres(form.getNombres());
		jefe.setApellidoPaterno(form.getApellidoPaterno());
		jefe.setApellidoMaterno(form.getApellidoMaterno());
		jefe.setEmail(form.getEmail());
		jefe.setTelefono(form.getTelefono());
		jefe.setCargo(form.getCargo());
		try {
			jefes.saveAndFlush(jefe);
		} catch (DataIntegrityViolationException e) {
			throw TraductorErroresBd.traducir(e);
		}
		bitacora.registrar("JefeDirecto", jefe.getId(), Operacion.CREAR, null, datosDe(jefe));
		return jefe;
	}

	/** Solo datos no personales: ver el Javadoc de la clase. */
	private Map<String, Object> datosDe(JefeDirecto j) {
		Map<String, Object> datos = new LinkedHashMap<>();
		datos.put("empresaId", j.getEmpresa().getId());
		datos.put("cargo", j.getCargo());
		return datos;
	}
}
