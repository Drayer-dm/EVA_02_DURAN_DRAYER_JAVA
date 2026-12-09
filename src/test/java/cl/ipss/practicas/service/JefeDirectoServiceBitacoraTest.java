package cl.ipss.practicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.ipss.practicas.model.entity.Empresa;
import cl.ipss.practicas.model.enums.Operacion;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.repository.JefeDirectoRepository;
import cl.ipss.practicas.repository.PersonaRepository;
import cl.ipss.practicas.service.bitacora.BitacoraPublicador;
import cl.ipss.practicas.service.dto.JefeDirectoForm;

/**
 * Al crear un jefe directo, la bitácora (Mongo, donde no se puede borrar) no recibe datos personales.
 */
@ExtendWith(MockitoExtension.class)
class JefeDirectoServiceBitacoraTest {

	@Mock
	private JefeDirectoRepository jefes;
	@Mock
	private EmpresaRepository empresas;
	@Mock
	private PersonaRepository personas;
	@Mock
	private BitacoraPublicador bitacora;

	@Test
	@SuppressWarnings("unchecked")
	void laBitacoraSoloRecibeEmpresaYCargo() {
		when(empresas.findById(2L)).thenReturn(Optional.of(new Empresa()));
		JefeDirectoForm form = new JefeDirectoForm();
		form.setEmpresaId(2L);
		form.setRut("10000013-K");
		form.setNombres("Nombre Secreto");
		form.setApellidoPaterno("Apellido Secreto");
		form.setEmail("secreto@example.com");
		form.setTelefono("+56 9 1234 5678");
		form.setCargo("Encargado");

		new JefeDirectoService(jefes, empresas, personas, bitacora).crear(form);

		ArgumentCaptor<Map<String, Object>> despues = ArgumentCaptor.forClass(Map.class);
		verify(bitacora).registrar(eq("JefeDirecto"), any(), eq(Operacion.CREAR), eq(null), despues.capture());
		assertEquals(Set.of("empresaId", "cargo"), despues.getValue().keySet());
		assertEquals("Encargado", despues.getValue().get("cargo"));
		assertNull(despues.getValue().get("nombres"));
	}
}
