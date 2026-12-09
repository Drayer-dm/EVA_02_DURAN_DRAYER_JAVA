package cl.ipss.practicas.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.JefeDirecto;

/**
 * Pruebas unitarias del validador de RUT, la normalización y la regla de RUT obligatorio.
 */
class RutValidatorTest {

	private final RutValidator validador = new RutValidator();

	@ParameterizedTest
	@ValueSource(strings = { "21345678-4", "76123456-0", "12456789-0", "13987654-7", "15234567-4", "16789012-1" })
	void aceptaRutValidosDeLosDatosDePrueba(String rut) {
		assertTrue(validador.isValid(rut, null), rut);
	}

	@ParameterizedTest
	@ValueSource(strings = { "21345678-5", "76123456-1", "12456789-K", "12345678", "abc", "", "1234567-", "123456789012-3",
			"12.456.789-0", "21345678-k" })
	void rechazaRutInvalidos(String rut) {
		assertFalse(validador.isValid(rut, null), rut);
	}

	@Test
	void aceptaNullPorqueLaObligatoriedadSeValidaAparte() {
		assertTrue(validador.isValid(null, null));
	}

	@Test
	void calculaDigitoVerificadorK() {
		// 10000013: suma = 3*2 + 1*3 + 0*4 + 0*5 + 0*6 + 0*7 + 0*2 + 1*3 = 12 -> 11 - 1 = 10 -> K
		assertEquals('K', RutValidator.calcularDv("10000013"));
		assertTrue(RutValidator.esValido("10000013-K"));
		assertFalse(RutValidator.esValido("10000013-0"));
	}

	@Test
	void calculaDigitoVerificadorCeroCuandoEsOnce() {
		assertEquals('0', RutValidator.calcularDv("12456789"));
	}

	@Test
	void normalizaPuntosEspaciosYMayusculas() {
		assertEquals("10000013-K", RutValidator.normalizar(" 10.000.013-k "));
		assertNull(RutValidator.normalizar("   "));
		assertNull(RutValidator.normalizar(null));
	}

	@Test
	void quitaLosCerosALaIzquierdaDelCuerpo() {
		assertEquals("1234567-4", RutValidator.normalizar("01234567-4"));
		assertEquals("1234567-4", RutValidator.normalizar("001.234.567-4"));
		assertEquals(RutValidator.normalizar("1234567-4"), RutValidator.normalizar("01234567-4"));
		// No toca los ceros internos ni el dígito verificador
		assertEquals("10200300-0", RutValidator.normalizar("10.200.300-0"));
		assertEquals("0-0", RutValidator.normalizar("000-0"));
	}

	@Test
	void unRutConCerosALaIzquierdaQuedaValidoTrasNormalizar() {
		assertTrue(RutValidator.esValido(RutValidator.normalizar("01234567-4")));
	}

	@Test
	void elSetterDePersonaNormalizaElRut() {
		Estudiante estudiante = new Estudiante();
		estudiante.setRut("21.345.678-4");
		assertEquals("21345678-4", estudiante.getRut());
	}

	@Test
	void elRutEsObligatorioSalvoParaElJefeDirecto() {
		assertFalse(new Estudiante().isRutObligatorioCumplido());
		assertTrue(new JefeDirecto().isRutObligatorioCumplido());
	}

	@Test
	void nombreCompletoUneLasPartesPresentes() {
		Estudiante estudiante = new Estudiante();
		estudiante.setNombres("Valentina Andrea");
		estudiante.setApellidoPaterno("Soto");
		assertEquals("Valentina Andrea Soto", estudiante.getNombreCompleto());
		estudiante.setApellidoMaterno("Muñoz");
		assertEquals("Valentina Andrea Soto Muñoz", estudiante.getNombreCompleto());
	}
}
