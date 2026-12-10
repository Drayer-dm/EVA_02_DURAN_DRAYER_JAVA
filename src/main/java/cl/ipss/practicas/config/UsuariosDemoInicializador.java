package cl.ipss.practicas.config;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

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
 * <p>Cada usuario tiene su propia clave: HMAC-SHA256 del nombre de usuario con
 * el secreto {@code app.usuarios-demo.secreto} (mínimo 32 caracteres), en
 * hexadecimal y recortada a 20 caracteres. Así conocer la clave de un usuario no
 * sirve para entrar como otro. {@code scripts/claves-demo.sh} calcula lo mismo.
 * El secreto y las claves nunca se escriben en los logs.</p>
 */
@Component
@ConditionalOnProperty(name = "app.usuarios-demo.habilitado", havingValue = "true")
public class UsuariosDemoInicializador implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(UsuariosDemoInicializador.class);
	private static final int LARGO_MAXIMO_USERNAME = 50;
	static final int LARGO_MINIMO_SECRETO = 32;
	static final int LARGO_CLAVE = 20;

	private final UsuarioRepository usuarios;
	private final EstudianteRepository estudiantes;
	private final ProfesorRepository profesores;
	private final PasswordEncoder codificador;
	private final String secreto;

	public UsuariosDemoInicializador(UsuarioRepository usuarios, EstudianteRepository estudiantes,
			ProfesorRepository profesores, PasswordEncoder codificador,
			@Value("${app.usuarios-demo.secreto:}") String secreto) {
		this.usuarios = usuarios;
		this.estudiantes = estudiantes;
		this.profesores = profesores;
		this.codificador = codificador;
		this.secreto = secreto;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (secreto == null || secreto.isBlank() || secreto.length() < LARGO_MINIMO_SECRETO) {
			// No se menciona el secreto, ni su valor ni su largo
			log.warn("Usuarios de demostración habilitados pero app.usuarios-demo.secreto está vacío o tiene "
					+ "menos de {} caracteres: no se crea ningún usuario", LARGO_MINIMO_SECRETO);
			return;
		}
		if (usuarios.count() > 0) {
			log.info("Ya existen usuarios: no se crean usuarios de demostración");
			return;
		}
		int creados = 0;
		for (Estudiante e : estudiantes.findAll()) {
			creados += crearSiFalta(e, Rol.ESTUDIANTE) ? 1 : 0;
		}
		for (Profesor p : profesores.findAll()) {
			creados += crearSiFalta(p, Rol.PROFESOR) ? 1 : 0;
		}
		log.info("Usuarios de demostración creados: {}", creados);
	}

	/**
	 * Clave de un usuario: HMAC-SHA256(clave = secreto, mensaje = username), ambos en UTF-8,
	 * en hexadecimal en minúsculas y recortada a 20 caracteres. Debe coincidir con scripts/claves-demo.sh.
	 */
	static String claveDe(String secreto, String username) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			String hex = HexFormat.of().formatHex(mac.doFinal(username.getBytes(StandardCharsets.UTF_8)));
			return hex.substring(0, LARGO_CLAVE);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HmacSHA256 no está disponible", e);
		}
	}

	private boolean crearSiFalta(Persona persona, Rol rol) {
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
		usuario.setPasswordHash(codificador.encode(claveDe(secreto, username)));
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
