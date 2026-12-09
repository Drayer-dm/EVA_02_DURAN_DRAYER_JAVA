package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.entity.JefeDirecto;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.service.dto.JefeDirectoForm;
import jakarta.validation.ConstraintViolationException;

/**
 * Registro de jefes directos (se deshace al terminar cada prueba).
 */
@SpringBootTest
@Transactional
class JefeDirectoServiceTest {

	private static final String MENSAJE_DUPLICADO = "Ya existe una persona registrada con esos datos";

	@Autowired
	private JefeDirectoService servicio;

	private JefeDirectoForm formularioValido() {
		JefeDirectoForm form = new JefeDirectoForm();
		form.setEmpresaId(2L);
		form.setRut("10.000.013-K");
		form.setNombres(" Jefe ");
		form.setApellidoPaterno("De Prueba");
		form.setApellidoMaterno("  ");
		form.setEmail("jefe.prueba@electrosur.example.com");
		form.setTelefono("");
		form.setCargo("Encargado de Obras");
		return form;
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void elJefeSeAsociaASuEmpresaYSeNormalizanLosTextos() {
		JefeDirecto creado = servicio.crear(formularioValido());

		assertNotNull(creado.getId());
		assertEquals(2L, creado.getEmpresa().getId());
		assertEquals("Jefe", creado.getNombres());
		assertNull(creado.getApellidoMaterno());
		assertNull(creado.getTelefono());
		assertEquals(1, servicio.listarPorEmpresa(2L).stream().filter(j -> j.getId().equals(creado.getId())).count());
		assertTrue(servicio.listarPorEmpresa(1L).stream().noneMatch(j -> j.getId().equals(creado.getId())));
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void rutDuplicadoDaUnMensajeGenerico() {
		JefeDirectoForm form = formularioValido();
		form.setRut("21345678-4"); // RUT de un estudiante de los datos de prueba
		ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.crear(form));
		assertEquals(MENSAJE_DUPLICADO, e.getMessage());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void correoDuplicadoDaElMismoMensajeGenerico() {
		JefeDirectoForm form = formularioValido();
		form.setEmail("valentina.soto@alumnos.example.com");
		ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.crear(form));
		assertEquals(MENSAJE_DUPLICADO, e.getMessage());
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void cargoDemasiadoLargoEsRechazado() {
		JefeDirectoForm form = formularioValido();
		form.setCargo("C".repeat(101));
		assertThrows(ConstraintViolationException.class, () -> servicio.crear(form));
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void empresaInexistenteEsRechazada() {
		JefeDirectoForm form = formularioValido();
		form.setEmpresaId(999_999L);
		assertThrows(cl.ipss.practicas.exception.RecursoNoEncontradoException.class, () -> servicio.crear(form));
	}
}
