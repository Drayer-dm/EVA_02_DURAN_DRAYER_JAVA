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
import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.seguridad.ComoProfesor;
import cl.ipss.practicas.service.dto.EmpresaForm;
import jakarta.validation.ConstraintViolationException;

/**
 * Registro de empresas (se deshace al terminar cada prueba).
 */
@SpringBootTest
@Transactional
class EmpresaServiceTest {

	@Autowired
	private EmpresaService servicio;

	private EmpresaForm formularioValido() {
		EmpresaForm form = new EmpresaForm();
		form.setRut("10.000.013-K");
		form.setRazonSocial("  Empresa de Prueba SpA ");
		form.setDireccion("Calle Falsa 123");
		form.setComuna("Santiago");
		form.setTelefono("+56 2 2222 3333");
		form.setSitioWeb("https://prueba.example.com");
		return form;
	}

	@Test
	@ComoEstudiante(personaId = 1)
	void elEstudiantePuedeRegistrarUnaEmpresaYSeNormalizanLosTextos() {
		EmpresaForm form = formularioValido();
		form.setRubro("   ");
		form.setEmail("");

		Empresa creada = servicio.crear(form);

		assertNotNull(creada.getId());
		assertEquals("10000013-K", creada.getRut());
		assertEquals("Empresa de Prueba SpA", creada.getRazonSocial());
		assertNull(creada.getRubro());
		assertNull(creada.getEmail());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void rutDuplicadoDaElMensajeAmigable() {
		EmpresaForm form = formularioValido();
		form.setRut("76123456-0"); // ya existe en los datos de prueba
		ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.crear(form));
		assertEquals("Ya existe una empresa registrada con ese RUT.", e.getMessage());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void rutConCerosALaIzquierdaTambienEsDuplicado() {
		EmpresaForm form = formularioValido();
		form.setRut("076.123.456-0");
		ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.crear(form));
		assertEquals("Ya existe una empresa registrada con ese RUT.", e.getMessage());
	}

	@Test
	@ComoProfesor(personaId = 4)
	void sitioWebConEsquemaPeligrosoEsRechazado() {
		EmpresaForm form = formularioValido();
		form.setSitioWeb("javascript:alert(1)");
		ConstraintViolationException e = assertThrows(ConstraintViolationException.class,
				() -> servicio.crear(form));
		assertTrue(e.getMessage().contains("http:// o https://"));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void telefonoSinFormatoEsRechazado() {
		EmpresaForm form = formularioValido();
		form.setTelefono("12  345 678");
		assertThrows(ConstraintViolationException.class, () -> servicio.crear(form));
	}

	@Test
	@ComoProfesor(personaId = 4)
	void formularioNuloEsRechazado() {
		assertThrows(ConstraintViolationException.class, () -> servicio.crear(null));
	}
}
