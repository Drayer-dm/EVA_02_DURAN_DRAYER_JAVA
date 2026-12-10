package cl.ipss.practicas.web;

import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import cl.ipss.practicas.config.UsuarioActual;
import cl.ipss.practicas.config.UsuarioAutenticado;
import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.exception.RecursoNoEncontradoException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.service.PracticaService;
import cl.ipss.practicas.service.dto.PracticaForm;
import cl.ipss.practicas.web.dto.EntradaHistorial;

/**
 * Pantallas de prácticas: lista, detalle, crear, editar y eliminar. El controlador
 * solo prepara la vista: qué puede ver o hacer cada perfil lo deciden las reglas y
 * los permisos de {@link PracticaService}. Los {@code @PreAuthorize} de aquí solo
 * evitan mostrar el formulario de edición a quien no puede usarlo.
 */
@Controller
@RequestMapping("/practicas")
public class PracticaController {

	private static final Logger log = LoggerFactory.getLogger(PracticaController.class);

	private static final String VISTA_FORMULARIO = "paginas/practicas/formulario";

	private final PracticaService practicas;
	private final OpcionesPractica opciones;

	public PracticaController(PracticaService practicas, OpcionesPractica opciones) {
		this.practicas = practicas;
		this.opciones = opciones;
	}

	/**
	 * Lista de prácticas con filtro por estado. Se consulta una sola vez y el
	 * filtro y los contadores de cada pestaña se calculan en memoria.
	 */
	@GetMapping
	public String listar(@RequestParam(required = false) EstadoPractica estado, Model modelo) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		List<Practica> todas = practicas.listar(null);

		Map<EstadoPractica, Long> contadores = todas.stream().collect(Collectors.groupingBy(
				Practica::getEstado, () -> new EnumMap<>(EstadoPractica.class), Collectors.counting()));
		List<Practica> visibles = estado == null ? todas
				: todas.stream().filter(p -> p.getEstado() == estado).toList();

		modelo.addAttribute("titulo", usuario.esProfesor() ? "Prácticas" : "Mis prácticas");
		modelo.addAttribute("esProfesor", usuario.esProfesor());
		modelo.addAttribute("practicas", visibles);
		modelo.addAttribute("estados", List.of(EstadoPractica.values()));
		modelo.addAttribute("estadoActual", estado);
		modelo.addAttribute("contadores", contadores);
		modelo.addAttribute("total", todas.size());
		return "paginas/practicas/lista";
	}

	// ------------------------------------------------------------------
	// Detalle
	// ------------------------------------------------------------------

	/** Detalle de una práctica. Una ajena o inexistente da el mismo 404 (lo decide el servicio). */
	@GetMapping("/{id}")
	public String detalle(@PathVariable Long id, Model modelo) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		Practica practica = practicas.obtener(id);

		// Duración inclusiva (el último día cuenta), redondeada a semanas completas, mínimo 1
		long dias = ChronoUnit.DAYS.between(practica.getFechaInicio(), practica.getFechaTermino()) + 1;
		long semanas = Math.max(1, Math.round(dias / 7.0));

		modelo.addAttribute("titulo", "Práctica en " + practica.getEmpresa().getRazonSocial());
		modelo.addAttribute("practica", practica);
		modelo.addAttribute("semanas", semanas);
		modelo.addAttribute("esProfesor", usuario.esProfesor());
		if (usuario.esProfesor()) {
			cargarHistorial(id, modelo);
		}
		return "paginas/practicas/detalle";
	}

	/** Si MongoDB falla, la página se muestra igual con el aviso "Historial no disponible". */
	private void cargarHistorial(Long id, Model modelo) {
		try {
			List<EntradaHistorial> historial = HistorialVista.construir(practicas.historial(id));
			modelo.addAttribute("historial", historial);
			modelo.addAttribute("historialDisponible", true);
		} catch (AccessDeniedException e) {
			throw e;
		} catch (RuntimeException e) {
			// Solo la clase del error: el mensaje del driver puede traer datos de conexión
			log.warn("No se pudo leer el historial de la práctica {} ({})", id, e.getClass().getSimpleName());
			modelo.addAttribute("historialDisponible", false);
		}
	}

	// ------------------------------------------------------------------
	// Crear
	// ------------------------------------------------------------------

	@GetMapping("/nueva")
	public String nueva(Model modelo) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		PracticaForm form = new PracticaForm();
		form.setEstado(EstadoPractica.PLANIFICADA);
		modelo.addAttribute("practicaForm", form);
		return formulario(modelo, usuario, null);
	}

	@PostMapping
	public String crear(@Valid @ModelAttribute("practicaForm") PracticaForm form, BindingResult resultado,
			Model modelo, RedirectAttributes flash) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		exigirCamposDelProfesor(usuario, form, resultado);
		if (!resultado.hasErrors()) {
			try {
				Practica creada = practicas.crear(form);
				flash.addFlashAttribute("mensajeExito", "Práctica registrada correctamente.");
				return "redirect:/practicas/" + creada.getId();
			} catch (ReglaNegocioException | RecursoNoEncontradoException e) {
				// Estos mensajes están escritos para el usuario (ver los servicios)
				resultado.reject("regla.negocio", e.getMessage());
			}
		}
		return formulario(modelo, usuario, null);
	}

	// ------------------------------------------------------------------
	// Editar (solo profesor)
	// ------------------------------------------------------------------

	@GetMapping("/{id}/editar")
	@PreAuthorize("hasRole('PROFESOR')")
	public String editar(@PathVariable Long id, Model modelo) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		Practica practica = practicas.obtener(id);
		modelo.addAttribute("practicaForm", PracticaForm.desde(practica));
		return formulario(modelo, usuario, id);
	}

	@PostMapping("/{id}")
	@PreAuthorize("hasRole('PROFESOR')")
	public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("practicaForm") PracticaForm form,
			BindingResult resultado, Model modelo, RedirectAttributes flash) {
		UsuarioAutenticado usuario = UsuarioActual.requerir();
		exigirCamposDelProfesor(usuario, form, resultado);
		if (!resultado.hasErrors()) {
			try {
				practicas.actualizar(id, form);
				flash.addFlashAttribute("mensajeExito", "Cambios guardados.");
				return "redirect:/practicas/" + id;
			} catch (ConflictoEdicionException e) {
				modelo.addAttribute("conflicto", true);
				modelo.addAttribute("mensajeConflicto", e.getMessage());
			} catch (ReglaNegocioException | RecursoNoEncontradoException e) {
				// Por ejemplo, empresa o jefe borrados mientras se editaba
				resultado.reject("regla.negocio", e.getMessage());
			}
		}
		return formulario(modelo, usuario, id);
	}

	// ------------------------------------------------------------------
	// Eliminar (solo profesor)
	// ------------------------------------------------------------------

	/** Página de confirmación: eliminar nunca se hace con un clic suelto. */
	@GetMapping("/{id}/eliminar")
	@PreAuthorize("hasRole('PROFESOR')")
	public String confirmarEliminar(@PathVariable Long id, Model modelo) {
		modelo.addAttribute("titulo", "Eliminar práctica");
		modelo.addAttribute("practica", practicas.obtener(id));
		return "paginas/practicas/eliminar";
	}

	@PostMapping("/{id}/eliminar")
	@PreAuthorize("hasRole('PROFESOR')")
	public String eliminar(@PathVariable Long id, @RequestParam(required = false) Long version,
			RedirectAttributes flash) {
		try {
			practicas.eliminar(id, version);
		} catch (ConflictoEdicionException e) {
			// Se vuelve a la confirmación: al recargarla trae la versión actual
			flash.addFlashAttribute("mensajeError", e.getMessage());
			return "redirect:/practicas/" + id + "/eliminar";
		} catch (ReglaNegocioException e) {
			flash.addFlashAttribute("mensajeError", e.getMessage());
			return "redirect:/practicas/" + id;
		}
		flash.addFlashAttribute("mensajeExito", "Práctica eliminada.");
		return "redirect:/practicas";
	}

	// ------------------------------------------------------------------
	// Apoyo
	// ------------------------------------------------------------------

	/**
	 * Ayuda de pantalla para el profesor: estudiante y estado son obligatorios para él
	 * (el estudiante no los envía). La regla definitiva la aplica el servicio.
	 */
	private void exigirCamposDelProfesor(UsuarioAutenticado usuario, PracticaForm form, BindingResult resultado) {
		if (!usuario.esProfesor()) {
			return;
		}
		if (form.getEstudianteId() == null && !resultado.hasFieldErrors("estudianteId")) {
			resultado.rejectValue("estudianteId", "obligatorio", "El estudiante es obligatorio");
		}
		if (form.getEstado() == null && !resultado.hasFieldErrors("estado")) {
			resultado.rejectValue("estado", "obligatorio", "El estado es obligatorio");
		}
	}

	/** Carga los combos y los datos comunes del formulario de crear y editar. */
	private String formulario(Model modelo, UsuarioAutenticado usuario, Long practicaId) {
		boolean edicion = practicaId != null;
		modelo.addAttribute("titulo", edicion ? "Editar práctica" : "Nueva práctica");
		modelo.addAttribute("seccionMenu", edicion ? "practicas" : "nueva");
		modelo.addAttribute("modoEdicion", edicion);
		modelo.addAttribute("practicaId", practicaId);
		modelo.addAttribute("accion", edicion ? "/practicas/" + practicaId : "/practicas");
		modelo.addAttribute("urlCancelar", edicion ? "/practicas/" + practicaId : "/practicas");
		modelo.addAttribute("esProfesor", usuario.esProfesor());
		if (usuario.esProfesor()) {
			modelo.addAttribute("estudiantes", opciones.estudiantes());
			modelo.addAttribute("estados", opciones.estados());
		}
		modelo.addAttribute("empresas", opciones.empresas());
		modelo.addAttribute("gruposJefes", opciones.jefesPorEmpresa());
		modelo.addAttribute("profesores", opciones.profesores());
		return VISTA_FORMULARIO;
	}
}
