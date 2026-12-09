package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.service.dto.MisDatosForm;
import cl.ipss.practicas.service.dto.PracticaForm;

/**
 * Los servicios fallan de forma cerrada: sin usuario autenticado, o con un principal que
 * no es un UsuarioAutenticado (por ejemplo el de @WithMockUser), no devuelven ni cambian nada.
 */
@SpringBootTest
@Transactional
class FallaSeguraServiciosTest {

	@Autowired
	private PracticaService practicaServicio;
	@Autowired
	private EstudianteService estudianteServicio;
	@Autowired
	private EmpresaService empresaServicio;

	private PracticaForm formularioValido() {
		PracticaForm form = new PracticaForm();
		form.setEstudianteId(1L);
		form.setEmpresaId(2L);
		form.setJefeDirectoId(7L);
		form.setProfesorId(4L);
		form.setFechaInicio(LocalDate.of(2028, 1, 10));
		form.setFechaTermino(LocalDate.of(2028, 4, 10));
		form.setDescripcionActividades("Apoyo en instalaciones eléctricas y lectura de planos.");
		form.setEstado(EstadoPractica.PLANIFICADA);
		return form;
	}

	@Test
	void sinUsuarioAutenticadoTodoFalla() {
		PracticaForm form = formularioValido();
		MisDatosForm misDatos = new MisDatosForm();
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.listar(null));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.obtener(1L));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.crear(form));
		assertThrows(AuthenticationCredentialsNotFoundException.class,
				() -> estudianteServicio.actualizarMisDatos(misDatos));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> empresaServicio.listar());
	}

	@Test
	@WithMockUser(roles = "ESTUDIANTE")
	void principalQueNoEsUsuarioAutenticadoComoEstudianteFalla() {
		PracticaForm form = formularioValido();
		MisDatosForm misDatos = new MisDatosForm();
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.listar(null));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.obtener(1L));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.crear(form));
		assertThrows(AuthenticationCredentialsNotFoundException.class,
				() -> estudianteServicio.actualizarMisDatos(misDatos));
	}

	@Test
	@WithMockUser(roles = "PROFESOR")
	void principalQueNoEsUsuarioAutenticadoComoProfesorFalla() {
		PracticaForm form = formularioValido();
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.listar(null));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.obtener(1L));
		assertThrows(AuthenticationCredentialsNotFoundException.class, () -> practicaServicio.crear(form));
	}

	@Test
	@WithMockUser(roles = "USER")
	void unRolDesconocidoEsDenegadoPorLaAnotacionDeClase() {
		PracticaForm form = formularioValido();
		MisDatosForm misDatos = new MisDatosForm();
		assertThrows(AccessDeniedException.class, () -> practicaServicio.listar(null));
		assertThrows(AccessDeniedException.class, () -> practicaServicio.obtener(1L));
		assertThrows(AccessDeniedException.class, () -> practicaServicio.crear(form));
		assertThrows(AccessDeniedException.class, () -> estudianteServicio.actualizarMisDatos(misDatos));
		assertThrows(AccessDeniedException.class, () -> empresaServicio.listar());
	}
}
