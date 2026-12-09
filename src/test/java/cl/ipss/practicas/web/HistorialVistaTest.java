package cl.ipss.practicas.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import cl.ipss.practicas.model.document.BitacoraCambio;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.web.dto.EntradaHistorial;

/**
 * Convierte la bitácora en líneas legibles: nombres de campos en español, hora de Chile,
 * y sin mostrar nombres internos desconocidos.
 */
class HistorialVistaTest {

	private BitacoraCambio cambio(Operacion operacion, Map<String, Object> antes, Map<String, Object> despues) {
		BitacoraCambio c = new BitacoraCambio();
		c.setOperacion(operacion);
		c.setUsuario("patricia.morales");
		c.setFecha(Instant.parse("2026-07-01T14:05:00Z")); // invierno: UTC-4
		c.setDatosAnteriores(antes);
		c.setDatosNuevos(despues);
		return c;
	}

	@Test
	void actualizacionListaSoloLosCamposQueCambiaron() {
		Map<String, Object> antes = new LinkedHashMap<>();
		antes.put("estado", "PLANIFICADA");
		antes.put("fechaTermino", "2026-11-27");
		antes.put("empresaId", 1L);
		antes.put("observaciones", null);
		Map<String, Object> despues = new LinkedHashMap<>(antes);
		despues.put("estado", "EN_CURSO");
		despues.put("empresaId", 2);
		despues.put("observaciones", "Nota");
		despues.put("campoInternoRaro", "x");

		EntradaHistorial e = HistorialVista.construir(List.of(cambio(Operacion.ACTUALIZAR, antes, despues))).get(0);
		assertEquals("Actualizada", e.operacion());
		assertEquals("01-07-2026 10:05", e.fecha());
		assertEquals("patricia.morales", e.usuario());
		// Orden estable; un id Integer vs Long con otro valor sí cuenta; la clave desconocida no se filtra
		assertEquals(List.of("Empresa", "Estado", "Observaciones", "Otro dato"), e.camposCambiados());
	}

	@Test
	void mismoIdComoIntegerYLongNoCuentaComoCambio() {
		List<String> campos = HistorialVista.camposCambiados(Map.of("empresaId", 1L), Map.of("empresaId", 1));
		assertTrue(campos.isEmpty());
	}

	@Test
	void creadaYEliminadaNoListanCampos() {
		List<EntradaHistorial> lista = HistorialVista.construir(List.of(
				cambio(Operacion.CREAR, null, Map.of("estado", "PLANIFICADA")),
				cambio(Operacion.ELIMINAR, Map.of("estado", "PLANIFICADA"), null)));
		assertEquals("Creada", lista.get(0).operacion());
		assertEquals("Eliminada", lista.get(1).operacion());
		assertTrue(lista.get(0).camposCambiados().isEmpty());
		assertTrue(lista.get(1).camposCambiados().isEmpty());
	}
}
