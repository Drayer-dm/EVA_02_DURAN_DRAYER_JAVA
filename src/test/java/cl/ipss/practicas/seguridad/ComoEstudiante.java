package cl.ipss.practicas.seguridad;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import org.springframework.security.test.context.support.WithSecurityContext;

/**
 * Simula un usuario con rol ESTUDIANTE cuya persona tiene el id indicado. No usa la
 * BD de usuarios ni la clave demo.
 */
@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = UsuarioSimuladoFactory.FactoryEstudiante.class)
public @interface ComoEstudiante {

	/** Id de la persona (estudiante o profesor) en los datos de prueba. */
	long personaId();

	String username() default "";
}
