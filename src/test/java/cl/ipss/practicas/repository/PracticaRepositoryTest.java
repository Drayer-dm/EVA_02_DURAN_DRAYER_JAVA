package cl.ipss.practicas.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.context.annotation.Import;

import cl.ipss.practicas.config.AuditoriaConfig;
import cl.ipss.practicas.config.AuditorAwareImpl;
import cl.ipss.practicas.model.entity.Carrera;
import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.JefeDirecto;
import cl.ipss.practicas.model.entity.Persona;
import cl.ipss.practicas.model.entity.Practica;
import cl.ipss.practicas.model.entity.Profesor;
import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.model.enums.EstadoPractica;
import jakarta.persistence.EntityManager;

/**
 * Pruebas contra el PostgreSQL real (datos de 02_datos_prueba.sql). Cada prueba
 * corre dentro de una transacción que se deshace al terminar (comportamiento
 * por defecto de @DataJpaTest).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import({ AuditoriaConfig.class, AuditorAwareImpl.class })
class PracticaRepositoryTest {

	@Autowired
	private PracticaRepository practicas;
	@Autowired
	private UsuarioRepository usuarios;
	@Autowired
	private JefeDirectoRepository jefes;
	@Autowired
	private PersonaRepository personas;
	@Autowired
	private EstudianteRepository estudiantes;
	@Autowired
	private CarreraRepository carreras;
	@Autowired
	private EntityManager em;

	@Test
	void leeLasTresPracticasDeLosDatosDePrueba() {
		assertEquals(3, practicas.listarConDetalle().size());
	}

	@Test
	void laPracticaUnoTraeSuDetalleSinCargaPerezosa() {
		em.clear();
		Practica practica = practicas.buscarPorIdConDetalle(1L).orElseThrow();
		// Con open-in-view desactivado la vista no puede cargar nada después: todo debe venir inicializado
		assertTrue(Hibernate.isInitialized(practica.getEstudiante()));
		assertTrue(Hibernate.isInitialized(practica.getEstudiante().getCarrera()));
		assertTrue(Hibernate.isInitialized(practica.getEmpresa()));
		assertTrue(Hibernate.isInitialized(practica.getJefeDirecto()));
		assertTrue(Hibernate.isInitialized(practica.getProfesor()));
		assertEquals("Valentina Andrea", practica.getEstudiante().getNombres());
		assertEquals(EstadoPractica.FINALIZADA, practica.getEstado());
	}

	@Test
	void filtraPorEstadoYPorEstudiante() {
		assertEquals(1, practicas.listarPorEstadoConDetalle(EstadoPractica.EN_CURSO).size());
		List<Practica> deValentina = practicas.listarPorEstudianteConDetalle(1L);
		assertEquals(1, deValentina.size());
		assertEquals(1L, deValentina.get(0).getId());
	}

	@Test
	void laHerenciaJoinedDevuelveCadaSubclase() {
		List<Persona> todas = personas.findAll();
		assertEquals(8, todas.size());
		assertEquals(3, todas.stream().filter(p -> p instanceof Estudiante).count());
		assertEquals(2, todas.stream().filter(p -> p instanceof Profesor).count());
		assertEquals(3, todas.stream().filter(p -> p instanceof JefeDirecto).count());
		assertEquals("Valentina Andrea Soto Muñoz", personas.findById(1L).orElseThrow().getNombreCompleto());
	}

	@Test
	void jefeSinRutEsValidoYSeBuscaPorEmpresa() {
		List<JefeDirecto> deEmpresaTres = jefes.findByEmpresaIdOrderByApellidoPaternoAscNombresAsc(3L);
		assertEquals(1, deEmpresaTres.size());
		assertEquals(null, deEmpresaTres.get(0).getRut());
		assertTrue(deEmpresaTres.get(0).isRutObligatorioCumplido());
	}

	@Test
	void existsPorRutYEmail() {
		assertTrue(personas.existsByRut("21345678-4"));
		assertFalse(personas.existsByRut("11111111-1"));
		assertTrue(estudiantes.existsByEmail("valentina.soto@alumnos.example.com"));
	}

	@Test
	void usuarioInexistenteNoSeEncuentra() {
		assertTrue(usuarios.findByUsername("no.existe").isEmpty());
	}

	@Test
	void guardaUnEstudianteConAuditoriaYTipoPorDefecto() {
		Carrera carrera = carreras.findAll().get(0);
		Estudiante nuevo = new Estudiante();
		nuevo.setRut("10.000.013-k");
		nuevo.setNombres("Prueba");
		nuevo.setApellidoPaterno("Temporal");
		nuevo.setEmail("prueba.temporal@alumnos.example.com");
		nuevo.setCarrera(carrera);

		estudiantes.saveAndFlush(nuevo);

		assertNotNull(nuevo.getId());
		assertNotNull(nuevo.getCreadoEn());
		assertEquals("sistema", nuevo.getCreadoPor());
		assertEquals(0L, nuevo.getVersion());
		assertTrue(estudiantes.existsByRut("10000013-K"));
		// la transacción se deshace al terminar la prueba
	}

	@Test
	void guardaUnaPracticaNueva() {
		Practica nueva = new Practica();
		nueva.setEstudiante(estudiantes.getReferenceById(1L));
		nueva.setEmpresa(em.getReference(cl.ipss.practicas.model.entity.Empresa.class, 2L));
		nueva.setJefeDirecto(jefes.getReferenceById(7L));
		nueva.setProfesor(em.getReference(Profesor.class, 4L));
		nueva.setFechaInicio(java.time.LocalDate.of(2027, 6, 1));
		nueva.setFechaTermino(java.time.LocalDate.of(2027, 9, 1));
		nueva.setDescripcionActividades("Apoyo en tareas de mantención eléctrica general.");

		assertEquals(EstadoPractica.PLANIFICADA, nueva.getEstado());
		practicas.saveAndFlush(nueva);
		assertNotNull(nueva.getId());
		assertEquals(4, practicas.count());
	}

	@Test
	void valoresPorDefectoSeInicializanEnJava() {
		assertTrue(new Usuario().isActivo());
		assertTrue(new Carrera().isActiva());
		assertEquals(EstadoPractica.PLANIFICADA, new Practica().getEstado());
	}
}
