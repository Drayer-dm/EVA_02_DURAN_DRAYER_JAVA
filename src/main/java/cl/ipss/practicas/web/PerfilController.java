package cl.ipss.practicas.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.service.EstudianteService;
import cl.ipss.practicas.service.dto.MisDatosForm;
import jakarta.validation.Valid;

/**
 * "Mi perfil" del estudiante: datos personales de solo lectura y formulario
 * para cambiar teléfono y dirección. No recibe ningún id: el servicio trabaja
 * siempre con el estudiante que inició sesión. Un profesor recibe 403.
 */
@Controller
@RequestMapping("/perfil")
@PreAuthorize("hasRole('ESTUDIANTE')")
public class PerfilController {

	private static final String VISTA = "paginas/perfil";

	private final EstudianteService estudiantes;

	public PerfilController(EstudianteService estudiantes) {
		this.estudiantes = estudiantes;
	}

	@GetMapping
	public String ver(Model modelo) {
		Estudiante perfil = estudiantes.miPerfil();
		MisDatosForm form = new MisDatosForm();
		form.setTelefono(perfil.getTelefono());
		form.setDireccion(perfil.getDireccion());
		modelo.addAttribute("misDatosForm", form);
		return mostrar(modelo, perfil);
	}

	@PostMapping
	public String guardar(@Valid @ModelAttribute("misDatosForm") MisDatosForm form, BindingResult resultado,
			Model modelo, RedirectAttributes flash) {
		if (!resultado.hasErrors()) {
			try {
				estudiantes.actualizarMisDatos(form);
				flash.addFlashAttribute("mensajeExito", "Tus datos se actualizaron.");
				return "redirect:/perfil";
			} catch (ConflictoEdicionException e) {
				resultado.reject("conflicto", e.getMessage());
			} catch (ReglaNegocioException e) {
				// Mensaje escrito para el usuario: se muestra como alerta del formulario
				resultado.reject("regla.negocio", e.getMessage());
			}
		}
		return mostrar(modelo, estudiantes.miPerfil());
	}

	private String mostrar(Model modelo, Estudiante perfil) {
		modelo.addAttribute("titulo", "Mi perfil");
		modelo.addAttribute("perfil", perfil);
		return VISTA;
	}
}
