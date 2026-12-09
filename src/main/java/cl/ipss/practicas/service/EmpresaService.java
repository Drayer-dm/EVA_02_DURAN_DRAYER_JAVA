package cl.ipss.practicas.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.service.bitacora.BitacoraPublicador;
import cl.ipss.practicas.service.dto.EmpresaForm;
import cl.ipss.practicas.validation.RutValidator;

/**
 * Consulta y registro de empresas (disponible para estudiantes y profesores).
 */
@Service
@PreAuthorize("hasAnyRole('ESTUDIANTE','PROFESOR')")
@Validated // valida los formularios también aquí (defensa en profundidad), no solo en el controlador
public class EmpresaService {

	private final EmpresaRepository empresas;
	private final BitacoraPublicador bitacora;

	public EmpresaService(EmpresaRepository empresas, BitacoraPublicador bitacora) {
		this.empresas = empresas;
		this.bitacora = bitacora;
	}

	@Transactional(readOnly = true)
	public List<Empresa> listar() {
		return empresas.findAllByOrderByRazonSocialAsc();
	}

	/** Una empresa por su id; si no existe, responde "no encontrada". */
	@Transactional(readOnly = true)
	public Empresa obtener(Long id) {
		return empresas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("La empresa no existe."));
	}

	@Transactional
	public Empresa crear(@Valid @NotNull EmpresaForm form) {
		String rut = RutValidator.normalizar(form.getRut());
		if (rut != null && empresas.existsByRut(rut)) {
			throw new ReglaNegocioException("Ya existe una empresa registrada con ese RUT.");
		}
		Empresa empresa = new Empresa();
		empresa.setRut(rut);
		// El formulario ya viene recortado y con los opcionales vacíos en null
		empresa.setRazonSocial(form.getRazonSocial());
		empresa.setRubro(form.getRubro());
		empresa.setDireccion(form.getDireccion());
		empresa.setComuna(form.getComuna());
		empresa.setTelefono(form.getTelefono());
		empresa.setEmail(form.getEmail());
		empresa.setSitioWeb(form.getSitioWeb());
		try {
			empresas.saveAndFlush(empresa);
		} catch (DataIntegrityViolationException e) {
			throw TraductorErroresBd.traducir(e);
		}
		bitacora.registrar("Empresa", empresa.getId(), Operacion.CREAR, null, datosDe(empresa));
		return empresa;
	}

	private Map<String, Object> datosDe(Empresa e) {
		Map<String, Object> datos = new LinkedHashMap<>();
		datos.put("rut", e.getRut());
		datos.put("razonSocial", e.getRazonSocial());
		datos.put("rubro", e.getRubro());
		datos.put("direccion", e.getDireccion());
		datos.put("comuna", e.getComuna());
		datos.put("telefono", e.getTelefono());
		datos.put("email", e.getEmail());
		datos.put("sitioWeb", e.getSitioWeb());
		return datos;
	}
}
