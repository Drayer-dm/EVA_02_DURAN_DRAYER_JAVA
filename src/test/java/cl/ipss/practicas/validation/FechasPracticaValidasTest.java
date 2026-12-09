package cl.ipss.practicas.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import cl.ipss.practicas.model.entity.Practica;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

/**
 * Pruebas unitarias de la validación de fechas de {@link Practica}.
 */
class FechasPracticaValidasTest {

	private static ValidatorFactory fabrica;

	@BeforeAll
	static void crearFabrica() {
		fabrica = Validation.buildDefaultValidatorFactory();
	}

	@AfterAll
	static void cerrarFabrica() {
		fabrica.close();
	}

	private Set<ConstraintViolation<Practica>> erroresDeFechaTermino(LocalDate inicio, LocalDate termino) {
		Practica practica = new Practica();
		practica.setFechaInicio(inicio);
		practica.setFechaTermino(termino);
		Set<ConstraintViolation<Practica>> errores = new java.util.HashSet<>(fabrica.getValidator().validate(practica));
		errores.removeIf(e -> !e.getPropertyPath().toString().equals("fechaTermino")
				|| !e.getMessage().contains("posterior"));
		return errores;
	}

	@Test
	void aceptaTerminoPosteriorAlInicio() {
		assertTrue(erroresDeFechaTermino(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 11, 27)).isEmpty());
	}

	@Test
	void rechazaTerminoIgualAlInicio() {
		assertEquals(1, erroresDeFechaTermino(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 3)).size());
	}

	@Test
	void rechazaTerminoAnteriorAlInicio() {
		assertEquals(1, erroresDeFechaTermino(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 7, 1)).size());
	}

	@Test
	void conFechasNulasNoOpinaPeroNotNullSiProtesta() {
		assertTrue(erroresDeFechaTermino(null, null).isEmpty());
		Practica practica = new Practica();
		assertTrue(fabrica.getValidator().validate(practica).stream()
				.anyMatch(e -> e.getPropertyPath().toString().equals("fechaInicio")));
	}
}
