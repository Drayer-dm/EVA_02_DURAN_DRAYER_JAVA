package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.ConstraintViolationException;

import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.exception.RecursoNoEncontradoException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.seguridad.ComoProfesor;
import cl.ipss.practicas.service.dto.PracticaForm;

/**
 * Pruebas del servicio de prácticas contra la BD de pruebas. Cada una se
 * deshace al terminar (no hay commit, así que tampoco se escribe en Mongo).
 */
@SpringBootTest
@Transactional
class PracticaServiceTest {

	@Autowired
	private PracticaService servicio;

	/** Formulario válido para el estudiante 1 en la empresa 2 (jefe 7), sin cruzarse con su práctica 1. */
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
	@ComoEstudiante(personaId = 1)
	void estudianteListaSoloSusPracticas() {
		List<Practica> lista = servicio.listar(null);
		assertEquals(1, lista.size());
		assertEquals(1L, lista.get(0).getId());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorListaTodasYFiltraPorEstado() {
		assertEquals(3, servicio.listar(null).size());
		assertEquals(1, servicio.listar(EstadoPractica.EN_CURSO).size());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoVeLaPracticaAjenaYRecibeNoEncontrada() {
		assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(2L));
		assertEquals(1L, servicio.obtener(1L).getId());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteCreaSiempreAsuNombreYPlanificada() {
		PracticaForm form = formularioValido();
		form.setEstudianteId(2L); // intento de crear a nombre de otro
		form.setEstado(EstadoPractica.FINALIZADA); // intento de elegir estado

		Practica creada = servicio.crear(form);

		assertEquals(1L, creada.getEstudiante().getId());
		assertEquals(EstadoPractica.PLANIFICADA, creada.getEstado());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorEligeEstudianteYEstado() {
		PracticaForm form = formularioValido();
		form.setEstudianteId(2L);
		form.setFechaInicio(LocalDate.of(2028, 2, 1));
		form.setFechaTermino(LocalDate.of(2028, 5, 1));
		form.setEstado(EstadoPractica.EN_CURSO);

		Practica creada = servicio.crear(form);

		assertEquals(2L, creada.getEstudiante().getId());
		assertEquals(EstadoPractica.EN_CURSO, creada.getEstado());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteNoPuedeActualizarNiEliminar() {
		PracticaForm form = PracticaForm.desde(servicio.obtener(1L));
		assertThrows(AccessDeniedException.class, () -> servicio.actualizar(1L, form));
		assertThrows(AccessDeniedException.class, () -> servicio.eliminar(1L, 0L));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void profesorPuedeActualizarYEliminar() {
		PracticaForm form = PracticaForm.desde(servicio.obtener(3L));
		form.setObservaciones("Convenio firmado.");
		Practica actualizada = servicio.actualizar(3L, form);
		assertEquals("Convenio firmado.", actualizada.getObservaciones());

		servicio.eliminar(3L, actualizada.getVersion());
		assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(3L));
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void estudianteQueListaPorEstadoNoRecibePracticasAjenas() {
		// La práctica 2 (de otro estudiante) está EN_CURSO: el estudiante 1 no debe verla
		assertTrue(servicio.listar(EstadoPractica.EN_CURSO).isEmpty());
		assertEquals(1, servicio.listar(EstadoPractica.FINALIZADA).size());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void practicaAjenaEInexistenteDanLaMismaRespuesta() {
		RecursoNoEncontradoException ajena = assertThrows(RecursoNoEncontradoException.class,
				() -> servicio.obtener(2L));
		RecursoNoEncontradoException inexistente = assertThrows(RecursoNoEncontradoException.class,
				() -> servicio.obtener(999_999L));
		assertEquals(inexistente.getMessage(), ajena.getMessage());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void alCrearComoEstudianteSeIgnoranLasObservaciones() {
		PracticaForm form = formularioValido();
		form.setObservaciones("Nota que un estudiante no debe poder dejar.");
		assertNull(servicio.crear(form).getObservaciones());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void alCrearComoProfesorSeConservanLasObservaciones() {
		PracticaForm form = formularioValido();
		form.setObservaciones("  Nota del profesor.  ");
		assertEquals("Nota del profesor.", servicio.crear(form).getObservaciones());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void eliminarConVersionDesactualizadaLanzaConflicto() {
		Long version = servicio.obtener(3L).getVersion();
		assertThrows(ConflictoEdicionException.class, () -> servicio.eliminar(3L, version + 1));
		// La práctica sigue existiendo
		assertEquals(3L, servicio.obtener(3L).getId());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void eliminarSinVersionEsRechazado() {
		assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(3L, null));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void jefeDeOtraEmpresaEsRechazado() {
		PracticaForm form = formularioValido();
		form.setJefeDirectoId(6L); // el jefe 6 es de la empresa 1
		ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.crear(form));
		assertTrue(e.getMessage().contains("jefe directo"));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void practicaSolapadaEsRechazada() {
		PracticaForm form = formularioValido();
		form.setFechaInicio(LocalDate.of(2026, 11, 1)); // se cruza con la práctica 1 (hasta 2026-11-27)
		form.setFechaTermino(LocalDate.of(2027, 2, 1));
		ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.crear(form));
		assertTrue(e.getMessage().contains("cruza"));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void practicaCanceladaNoCuentaParaElSolape() {
		PracticaForm cancelada = PracticaForm.desde(servicio.obtener(1L));
		cancelada.setEstado(EstadoPractica.CANCELADA);
		servicio.actualizar(1L, cancelada);

		PracticaForm form = formularioValido();
		form.setFechaInicio(LocalDate.of(2026, 11, 1));
		form.setFechaTermino(LocalDate.of(2027, 2, 1));
		assertEquals(1L, servicio.crear(form).getEstudiante().getId());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void actualizarIgnoraLaPropiaPracticaEnElSolape() {
		PracticaForm form = PracticaForm.desde(servicio.obtener(1L));
		form.setFechaTermino(form.getFechaTermino().minusDays(1)); // sigue dentro de su propio rango
		assertEquals(form.getFechaTermino(), servicio.actualizar(1L, form).getFechaTermino());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void fechaTerminoNoPosteriorEsRechazada() {
		PracticaForm form = formularioValido();
		form.setFechaTermino(form.getFechaInicio());
		// El servicio valida el formulario (@Validated + @FechasPracticaValidas) antes de aplicar las reglas
		var error = assertThrows(ConstraintViolationException.class, () -> servicio.crear(form));
		assertTrue(error.getMessage().contains("posterior a la fecha de inicio"));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void versionDesactualizadaLanzaConflicto() {
		PracticaForm form = PracticaForm.desde(servicio.obtener(1L));
		form.setVersion(form.getVersion() + 1);
		assertThrows(ConflictoEdicionException.class, () -> servicio.actualizar(1L, form));
	}
}
