package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.ConstraintViolationException;

import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.seguridad.ComoProfesor;
import cl.ipss.practicas.service.dto.MisDatosForm;

/**
 * El estudiante solo puede cambiar sus propios datos (se deshace al terminar cada prueba).
 */
@SpringBootTest
@Transactional
class EstudianteServiceTest {

	@Autowired
	private EstudianteService servicio;
	@Autowired
	private EstudianteRepository estudiantes;

	@Test
	@ComoEstudiante(personaId = 1)
	void actualizaSoloSusPropiosDatos() {
		String direccionDelOtro = estudiantes.findById(2L).orElseThrow().getDireccion();
		MisDatosForm form = new MisDatosForm();
		form.setTelefono("+56 9 1111 2222");
		form.setDireccion("Calle Nueva 123, Puente Alto");

		servicio.actualizarMisDatos(form);

		assertEquals("+56 9 1111 2222", estudiantes.findById(1L).orElseThrow().getTelefono());
		assertEquals("Calle Nueva 123, Puente Alto", estudiantes.findById(1L).orElseThrow().getDireccion());
		assertEquals(direccionDelOtro, estudiantes.findById(2L).orElseThrow().getDireccion());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void datosEnBlancoSeGuardanComoNulos() {
		MisDatosForm form = new MisDatosForm();
		form.setTelefono("  ");
		form.setDireccion("");
		servicio.actualizarMisDatos(form);
		assertNull(servicio.miPerfil().getTelefono());
		assertNull(servicio.miPerfil().getDireccion());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void telefonoConFormatoInvalidoEsRechazado() {
		MisDatosForm form = new MisDatosForm();
		form.setTelefono("12-345-678");
		assertThrows(ConstraintViolationException.class, () -> servicio.actualizarMisDatos(form));
		form.setTelefono("1234567"); // 7 dígitos
		assertThrows(ConstraintViolationException.class, () -> servicio.actualizarMisDatos(form));
		form.setTelefono("1234  5678"); // dos espacios seguidos
		assertThrows(ConstraintViolationException.class, () -> servicio.actualizarMisDatos(form));
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void formularioNuloEsRechazado() {
		assertThrows(ConstraintViolationException.class, () -> servicio.actualizarMisDatos(null));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorNoPuedeUsarLaEdicionDeEstudiante() {
		assertThrows(AccessDeniedException.class, () -> servicio.actualizarMisDatos(new MisDatosForm()));
		assertThrows(AccessDeniedException.class, () -> servicio.miPerfil());
		assertEquals(3, servicio.listar().size());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoPuedeListarATodosLosEstudiantes() {
		assertThrows(AccessDeniedException.class, () -> servicio.listar());
	}
}
