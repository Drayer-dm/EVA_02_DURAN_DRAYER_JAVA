package cl.ipss.practicas.web;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.service.EmpresaService;
import cl.ipss.practicas.service.JefeDirectoService;
import cl.ipss.practicas.service.dto.EmpresaForm;
import cl.ipss.practicas.service.dto.JefeDirectoForm;
import cl.ipss.practicas.web.dto.EmpresaResumen;
import jakarta.validation.Valid;

/**
 * Pantallas de empresas y de sus jefes directos (estudiantes y profesores).
 * Los permisos y las reglas las aplican {@link EmpresaService} y {@link JefeDirectoService}.
 */
@Controller
@RequestMapping("/empresas")
public class EmpresaController {

	private static final String VISTA_FORMULARIO = "paginas/empresas/formulario";
	private static final String VISTA_DETALLE = "paginas/empresas/detalle";

	private final EmpresaService empresas;
	private final JefeDirectoService jefes;

	public EmpresaController(EmpresaService empresas, JefeDirectoService jefes) {
		this.empresas = empresas;
		this.jefes = jefes;
	}

	/**
	 * La empresa del jefe directo sale siempre de la URL: se ignora cualquier
	 * "empresaId" que venga en el formulario.
	 */
	@InitBinder("jefeForm")
	void protegerEmpresaDelJefe(WebDataBinder binder) {
		binder.setDisallowedFields("empresaId");
	}

	/** Formulario de jefe con la empresa de la URL ya fijada (solo existe en /empresas/{id}/...). */
	@ModelAttribute("jefeForm")
	JefeDirectoForm jefeForm(@PathVariable(name = "id", required = false) Long id) {
		JefeDirectoForm form = new JefeDirectoForm();
		form.setEmpresaId(id);
		return form;
	}

	@GetMapping
	public String listar(Model modelo) {
		// Una sola consulta con group by para contar los jefes de todas las empresas
		Map<Long, Long> jefesPorEmpresa = jefes.contarPorEmpresa();
		List<EmpresaResumen> resumenes = empresas.listar().stream()
				.map(e -> new EmpresaResumen(e.getId(), e.getRazonSocial(), e.getRubro(), e.getComuna(),
						e.getTelefono(), jefesPorEmpresa.getOrDefault(e.getId(), 0L).intValue()))
				.toList();
		modelo.addAttribute("titulo", "Empresas");
		modelo.addAttribute("empresas", resumenes);
		return "paginas/empresas/lista";
	}

	@GetMapping("/nueva")
	public String nueva(Model modelo) {
		modelo.addAttribute("empresaForm", new EmpresaForm());
		return formulario(modelo);
	}

	@PostMapping
	public String crear(@Valid @ModelAttribute("empresaForm") EmpresaForm form, BindingResult resultado,
			Model modelo, RedirectAttributes flash) {
		if (!resultado.hasErrors()) {
			try {
				Empresa creada = empresas.crear(form);
				flash.addFlashAttribute("mensajeExito", "Empresa registrada correctamente.");
				return "redirect:/empresas/" + creada.getId();
			} catch (ReglaNegocioException e) {
				// Mensaje escrito para el usuario (por ejemplo, RUT repetido)
				resultado.reject("regla.negocio", e.getMessage());
			}
		}
		return formulario(modelo);
	}

	@GetMapping("/{id}")
	public String detalle(@PathVariable Long id, Model modelo) {
		return detalle(id, modelo, VISTA_DETALLE);
	}

	@PostMapping("/{id}/jefes")
	public String agregarJefe(@PathVariable Long id, @Valid @ModelAttribute("jefeForm") JefeDirectoForm form,
			BindingResult resultado, Model modelo, RedirectAttributes flash) {
		if (!resultado.hasErrors()) {
			try {
				jefes.crear(form);
				flash.addFlashAttribute("mensajeExito", "Jefe directo agregado correctamente.");
				return "redirect:/empresas/" + id;
			} catch (ReglaNegocioException e) {
				resultado.reject("regla.negocio", e.getMessage());
			}
		}
		return detalle(id, modelo, VISTA_DETALLE);
	}

	// ------------------------------------------------------------------
	// Apoyo
	// ------------------------------------------------------------------

	private String formulario(Model modelo) {
		modelo.addAttribute("titulo", "Registrar empresa");
		return VISTA_FORMULARIO;
	}

	private String detalle(Long id, Model modelo, String vista) {
		Empresa empresa = empresas.obtener(id);
		modelo.addAttribute("titulo", empresa.getRazonSocial());
		modelo.addAttribute("empresa", empresa);
		modelo.addAttribute("jefes", jefes.listarPorEmpresa(id));
		return vista;
	}
}
