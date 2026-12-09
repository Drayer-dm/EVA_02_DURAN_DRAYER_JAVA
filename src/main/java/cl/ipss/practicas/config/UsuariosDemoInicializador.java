package cl.ipss.practicas.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Estudiante;
import cl.ipss.practicas.model.entity.Persona;
import cl.ipss.practicas.model.entity.Profesor;
import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.model.enums.Rol;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.repository.UsuarioRepository;

/**
 * Crea usuarios de demostración al arrancar, solo si
 * app.usuarios-demo.habilitado=true y únicamente en el primer arranque (tabla
 * usuario vacía). Así las personas que se den de alta después nunca reciben una
 * clave de demostración.
 *
 * <p>Hay una clave por rol (estudiante y profesor) para que un estudiante no
 * pueda entrar como profesor con la clave compartida. Cada clave debe tener al
 * menos 12 caracteres y ser distinta de la otra; si no, no se crea nada. Las
 * claves salen del archivo .env y nunca se escriben en los logs.</p>
 */
@Component
@ConditionalOnProperty(name = "app.usuarios-demo.habilitado", havingValue = "true")
public class UsuariosDemoInicializador implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(UsuariosDemoInicializador.class);
	private static final int LARGO_MAXIMO_USERNAME = 50;
	static final int LARGO_MINIMO_CLAVE = 12;

	private final UsuarioRepository usuarios;
	private final EstudianteRepository estudiantes;
	private final ProfesorRepository profesores;
	private final PasswordEncoder codificador;
	private final String claveEstudiante;
	private final String claveProfesor;

	public UsuariosDemoInicializador(UsuarioRepository usuarios, EstudianteRepository estudiantes,
			ProfesorRepository profesores, PasswordEncoder codificador,
			@Value("${app.usuarios-demo.clave-estudiante:}") String claveEstudiante,
			@Value("${app.usuarios-demo.clave-profesor:}") String claveProfesor) {
		this.usuarios = usuarios;
		this.estudiantes = estudiantes;
		this.profesores = profesores;
		this.codificador = codificador;
		this.claveEstudiante = claveEstudiante;
		this.claveProfesor = claveProfesor;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!clavesValidas()) {
			// No se menciona ninguna clave, ni su valor ni su largo
			log.warn("Usuarios de demostración habilitados pero las claves por rol no son válidas "
					+ "(vacías, de menos de {} caracteres o iguales entre sí): no se crea ningún usuario",
					LARGO_MINIMO_CLAVE);
			return;
		}
		if (usuarios.count() > 0) {
			log.info("Ya existen usuarios: no se crean usuarios de demostración");
			return;
		}
		// Se codifica una sola vez por rol: bcrypt es lento a propósito
		String hashEstudiante = codificador.encode(claveEstudiante);
		String hashProfesor = codificador.encode(claveProfesor);
		int creados = 0;
		for (Estudiante e : estudiantes.findAll()) {
			creados += crearSiFalta(e, Rol.ESTUDIANTE, hashEstudiante) ? 1 : 0;
		}
		for (Profesor p : profesores.findAll()) {
			creados += crearSiFalta(p, Rol.PROFESOR, hashProfesor) ? 1 : 0;
		}
		log.info("Usuarios de demostración creados: {}", creados);
	}

	private boolean clavesValidas() {
		return claveValida(claveEstudiante) && claveValida(claveProfesor) && !claveEstudiante.equals(claveProfesor);
	}

	private static boolean claveValida(String clave) {
		return clave != null && !clave.isBlank() && clave.length() >= LARGO_MINIMO_CLAVE;
	}

	private boolean crearSiFalta(Persona persona, Rol rol, String hash) {
		if (usuarios.existsByPersonaId(persona.getId())) {
			return false;
		}
		String username = nombreDeUsuario(persona.getEmail());
		if (username.isBlank() || usuarios.existsByUsername(username)) {
			log.warn("No se creó usuario para la persona {}: el nombre de usuario '{}' no es utilizable",
					persona.getId(), username);
			return false;
		}
		Usuario usuario = new Usuario();
		usuario.setUsername(username);
		usuario.setPasswordHash(hash);
		usuario.setRol(rol);
		usuario.setPersona(persona);
		usuarios.save(usuario);
		return true;
	}

	/** Parte del correo antes de la @ (por ejemplo valentina.soto). */
	private static String nombreDeUsuario(String email) {
		if (email == null) {
			return "";
		}
		int arroba = email.indexOf('@');
		String local = (arroba >= 0 ? email.substring(0, arroba) : email).trim().toLowerCase();
		return local.length() > LARGO_MAXIMO_USERNAME ? local.substring(0, LARGO_MAXIMO_USERNAME) : local;
	}
}
