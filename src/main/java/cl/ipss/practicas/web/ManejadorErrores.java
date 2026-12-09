package cl.ipss.practicas.web;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import cl.ipss.practicas.exception.ConflictoEdicionException;
import cl.ipss.practicas.exception.RecursoNoEncontradoException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * Convierte las excepciones en páginas de error con el código HTTP correcto
 * (templates/error/). Reglas de este manejador:
 * <ul>
 * <li>La página nunca muestra el mensaje de la excepción, trazas ni rutas internas
 * (como {@code crear.form.campo}): los textos de las páginas son fijos.</li>
 * <li>En el log se anota solo la clase del error y la ruta (WARN para errores del
 * usuario). Nunca se anota la causa de la BD ni el mensaje de las validaciones, porque
 * pueden traer valores escritos por el usuario.</li>
 * <li>Un error inesperado (500) es un fallo de programación: se registra completo en ERROR.</li>
 * </ul>
 * Los errores que ocurren fuera de MVC los muestra Spring Boot con las mismas páginas.
 */
@ControllerAdvice
public class ManejadorErrores {

	private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

	/** No existe, o el usuario no puede verlo (se responde igual para no revelar que existe). */
	@ExceptionHandler(RecursoNoEncontradoException.class)
	public ModelAndView noEncontrado(RecursoNoEncontradoException e, HttpServletRequest peticion) {
		avisar(e, peticion);
		return pagina(HttpStatus.NOT_FOUND);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ModelAndView accesoDenegado(AccessDeniedException e, HttpServletRequest peticion) {
		avisar(e, peticion);
		return pagina(HttpStatus.FORBIDDEN);
	}

	/** Parámetros inválidos (por ejemplo {@code ?estado=XYZ} o {@code /practicas/abc}). */
	@ExceptionHandler({ TypeMismatchException.class, BindException.class, HttpMessageNotReadableException.class,
			ReglaNegocioException.class })
	public ModelAndView solicitudInvalida(Exception e, HttpServletRequest peticion) {
		avisar(e, peticion);
		return pagina(HttpStatus.BAD_REQUEST);
	}

	/** Falló una validación de un servicio. Se anotan los campos, no los valores ni el mensaje. */
	@ExceptionHandler(ConstraintViolationException.class)
	public ModelAndView validacionFallida(ConstraintViolationException e, HttpServletRequest peticion) {
		String campos = e.getConstraintViolations().stream().map(v -> v.getPropertyPath().toString())
				.collect(Collectors.joining(", "));
		log.warn("Validación fallida en {} {} (campos: {})", peticion.getMethod(), peticion.getRequestURI(), campos);
		return pagina(HttpStatus.BAD_REQUEST);
	}

	/** Solo llega aquí si ningún controlador lo atrapó (los formularios lo muestran como alerta). */
	@ExceptionHandler(ConflictoEdicionException.class)
	public ModelAndView conflicto(ConflictoEdicionException e, HttpServletRequest peticion) {
		avisar(e, peticion);
		return pagina(HttpStatus.CONFLICT);
	}

	/**
	 * Cualquier otra excepción. Las que Spring ya trae con su código (ruta inexistente,
	 * método no permitido, falta un parámetro...) conservan ese código; el resto es un 500.
	 */
	@ExceptionHandler(Exception.class)
	public ModelAndView otro(Exception e, HttpServletRequest peticion) {
		if (e instanceof ErrorResponse respuesta && respuesta.getStatusCode().is4xxClientError()) {
			avisar(e, peticion);
			HttpStatus estado = HttpStatus.resolve(respuesta.getStatusCode().value());
			return pagina(estado == null ? HttpStatus.BAD_REQUEST : estado);
		}
		// Error de programación: aquí sí va la excepción completa
		log.error("Error inesperado en {} {}", peticion.getMethod(), peticion.getRequestURI(), e);
		return pagina(HttpStatus.INTERNAL_SERVER_ERROR);
	}

	private void avisar(Exception e, HttpServletRequest peticion) {
		log.warn("{} en {} {}", e.getClass().getSimpleName(), peticion.getMethod(), peticion.getRequestURI());
	}

	/** Elige la plantilla según el código: 400, 403, 404, 409 y 500 tienen página propia. */
	private ModelAndView pagina(HttpStatus estado) {
		String vista = switch (estado) {
			case FORBIDDEN, NOT_FOUND, CONFLICT, INTERNAL_SERVER_ERROR -> "error/" + estado.value();
			default -> "error/400"; // el resto de errores del cliente (por ejemplo 405) usa la página de solicitud no válida
		};
		ModelAndView mv = new ModelAndView(vista);
		mv.setStatus(estado);
		return mv;
	}
}
