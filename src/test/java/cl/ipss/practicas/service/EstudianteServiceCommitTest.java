package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import cl.ipss.practicas.model.document.BitacoraCambio;
import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.mongo.BitacoraCambioRepository;
import cl.ipss.practicas.seguridad.ComoEstudiante;
import cl.ipss.practicas.service.dto.MisDatosForm;

/**
 * Pruebas con commit real (NO es @Transactional): la bitácora de Mongo solo se escribe
 * tras el commit y el perfil se lee sin una sesión de Hibernate abierta. Cada prueba
 * deja los datos del estudiante como estaban; los documentos de Mongo quedan (no se pueden borrar).
 */
@SpringBootTest
class EstudianteServiceCommitTest {

	@Autowired
	private EstudianteService servicio;
	@Autowired
	private BitacoraCambioRepository bitacora;

	@Test
	@ComoEstudiante(personaId = 1)
	void elPerfilTraeLaCarreraSinSesionAbierta() {
		Estudiante perfil = servicio.miPerfil();
		assertTrue(Hibernate.isInitialized(perfil.getCarrera()));
		assertFalse(perfil.getCarrera().getNombre().isBlank());
	}

	@Test
	@ComoEstudiante(personaId = 1, username = "estudiante.bitacora")
	void laBitacoraRegistraSoloLosNombresDeLosCamposModificados() {
		Estudiante original = servicio.miPerfil();
		String telefonoOriginal = original.getTelefono();
		String direccionOriginal = original.getDireccion();
		String telefonoNuevo = "+56 9 5555 4444";
		try {
			MisDatosForm form = new MisDatosForm();
			form.setTelefono(telefonoNuevo);
			form.setDireccion(direccionOriginal); // sin cambio
			servicio.actualizarMisDatos(form);

			List<BitacoraCambio> registros = bitacora.findByEntidadAndEntidadIdOrderByFechaDesc("Estudiante", 1L);
			BitacoraCambio ultimo = registros.get(0);
			assertEquals(Operacion.ACTUALIZAR, ultimo.getOperacion());
			assertEquals("estudiante.bitacora", ultimo.getUsuario());
			assertNull(ultimo.getDatosAnteriores());
			assertEquals(Map.of("camposModificados", List.of("telefono")), ultimo.getDatosNuevos());
			assertFalse(ultimo.getDatosNuevos().toString().contains(telefonoNuevo));
		} finally {
			MisDatosForm restaurar = new MisDatosForm();
			restaurar.setTelefono(telefonoOriginal);
			restaurar.setDireccion(direccionOriginal);
			servicio.actualizarMisDatos(restaurar);
		}
	}
}
