package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import cl.ipss.practicas.model.document.BitacoraCambio;
import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.enums.EstadoPractica;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.PracticaRepository;
import cl.ipss.practicas.repository.mongo.BitacoraCambioRepository;
import cl.ipss.practicas.seguridad.ComoProfesor;
import cl.ipss.practicas.service.dto.PracticaForm;

/**
 * Prueba con commit real (NO es @Transactional): la bitácora de Mongo solo se
 * escribe después del commit. La práctica creada se elimina al final. Los
 * documentos de Mongo quedan (el usuario de la app no puede borrarlos).
 */
@SpringBootTest
class BitacoraMongoTest {

	@Autowired
	private PracticaService servicio;
	@Autowired
	private PracticaRepository practicas;
	@Autowired
	private BitacoraCambioRepository bitacora;
	@Autowired
	private PlatformTransactionManager transacciones;

	@Test
	@ComoProfesor(personaId = 4, username = "profesor.bitacora")
	void crearYEliminarDejanRegistroEnMongo() {
		PracticaForm form = new PracticaForm();
		form.setEstudianteId(1L);
		form.setEmpresaId(2L);
		form.setJefeDirectoId(7L);
		form.setProfesorId(4L);
		form.setFechaInicio(LocalDate.of(2030, 3, 1));
		form.setFechaTermino(LocalDate.of(2030, 6, 1));
		form.setDescripcionActividades("Práctica temporal de la prueba de bitácora.");
		form.setEstado(EstadoPractica.PLANIFICADA);

		Practica creada = servicio.crear(form);
		Long id = creada.getId();
		try {
			List<BitacoraCambio> tras = bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Practica", id);
			assertEquals(1, tras.size());
			BitacoraCambio crear = tras.get(0);
			assertEquals(Operacion.CREAR, crear.getOperacion());
			assertEquals("profesor.bitacora", crear.getUsuario());
			assertEquals("PROFESOR", crear.getRol());
			assertNull(crear.getDatosAnteriores());
			assertEquals("2030-03-01", crear.getDatosNuevos().get("fechaInicio"));
			assertEquals(1L, ((Number) crear.getDatosNuevos().get("estudianteId")).longValue());
		} finally {
			servicio.eliminar(id, creada.getVersion());
		}

		assertFalse(practicas.existsById(id));
		List<BitacoraCambio> todas = bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Practica", id);
		assertEquals(2, todas.size());
		BitacoraCambio eliminar = todas.get(0);
		assertEquals(Operacion.ELIMINAR, eliminar.getOperacion());
		assertEquals("profesor.bitacora", eliminar.getUsuario());
		assertNotNull(eliminar.getDatosAnteriores());
		assertNull(eliminar.getDatosNuevos());
		assertEquals(Operacion.CREAR, todas.get(1).getOperacion());
	}

	/** Formulario de una práctica temporal (en una fecha lejana para no cruzarse con los datos de prueba). */
	private PracticaForm formulario(LocalDate inicio) {
		PracticaForm form = new PracticaForm();
		form.setEstudianteId(1L);
		form.setEmpresaId(2L);
		form.setJefeDirectoId(7L);
		form.setProfesorId(4L);
		form.setFechaInicio(inicio);
		form.setFechaTermino(inicio.plusMonths(3));
		form.setDescripcionActividades("Práctica temporal de la prueba de bitácora.");
		form.setEstado(EstadoPractica.PLANIFICADA);
		return form;
	}

	@Test
	@ComoProfesor(personaId = 4, username = "profesor.rollback")
	void siLaTransaccionHaceRollbackNoQuedaNingunDocumentoEnMongo() {
		PracticaForm form = formulario(LocalDate.of(2032, 3, 1));
		Long[] id = new Long[1];

		new TransactionTemplate(transacciones).executeWithoutResult(estado -> {
			id[0] = servicio.crear(form).getId();
			estado.setRollbackOnly();
		});

		assertNotNull(id[0]);
		assertFalse(practicas.existsById(id[0]));
		assertTrue(bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Practica", id[0]).isEmpty());
	}

	@Test
	@ComoProfesor(personaId = 4, username = "profesor.actualiza")
	void actualizarGuardaLosDatosDeAntesYDeDespues() {
		Practica creada = servicio.crear(formulario(LocalDate.of(2031, 3, 1)));
		Long id = creada.getId();
		try {
			PracticaForm cambio = PracticaForm.desde(creada);
			cambio.setEstado(EstadoPractica.EN_CURSO);
			cambio.setObservaciones("Nota del profesor");
			Practica actualizada = servicio.actualizar(id, cambio);

			BitacoraCambio registro = bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Practica", id).get(0);
			assertEquals(Operacion.ACTUALIZAR, registro.getOperacion());
			assertEquals("PLANIFICADA", registro.getDatosAnteriores().get("estado"));
			assertNull(registro.getDatosAnteriores().get("observaciones"));
			assertEquals("EN_CURSO", registro.getDatosNuevos().get("estado"));
			assertEquals("Nota del profesor", registro.getDatosNuevos().get("observaciones"));
			assertEquals("2031-03-01", registro.getDatosNuevos().get("fechaInicio"));

			servicio.eliminar(id, actualizada.getVersion());
		} finally {
			if (practicas.existsById(id)) {
				practicas.deleteById(id);
			}
		}
	}
}
