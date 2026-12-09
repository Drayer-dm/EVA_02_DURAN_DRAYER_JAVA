package cl.ipss.practicas.model.document;

import java.time.Instant;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import cl.ipss.practicas.model.enums.Operacion;

/**
 * Registro de una operación (crear, actualizar o eliminar) sobre una entidad.
 * Es de solo inserción: el usuario de MongoDB no puede editar ni borrar.
 * Respeta el $jsonSchema de database/mongodb/01_init.js.
 *
 * <p>Nunca se deben copiar datos sensibles (como password_hash) en
 * datosAnteriores ni en datosNuevos.
 */
@Document("bitacora_cambios")
public class BitacoraCambio {

	@Id
	private String id;

	/** Nombre de la entidad afectada, por ejemplo "Practica". */
	private String entidad;

	private Long entidadId;

	private Operacion operacion;

	private String usuario;

	/** ESTUDIANTE, PROFESOR o SISTEMA (valores que acepta el esquema de la colección). */
	private String rol;

	private Instant fecha;

	private Map<String, Object> datosAnteriores;

	private Map<String, Object> datosNuevos;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getEntidad() {
		return entidad;
	}

	public void setEntidad(String entidad) {
		this.entidad = entidad;
	}

	public Long getEntidadId() {
		return entidadId;
	}

	public void setEntidadId(Long entidadId) {
		this.entidadId = entidadId;
	}

	public Operacion getOperacion() {
		return operacion;
	}

	public void setOperacion(Operacion operacion) {
		this.operacion = operacion;
	}

	public String getUsuario() {
		return usuario;
	}

	public void setUsuario(String usuario) {
		this.usuario = usuario;
	}

	public String getRol() {
		return rol;
	}

	public void setRol(String rol) {
		this.rol = rol;
	}

	public Instant getFecha() {
		return fecha;
	}

	public void setFecha(Instant fecha) {
		this.fecha = fecha;
	}

	public Map<String, Object> getDatosAnteriores() {
		return datosAnteriores;
	}

	public void setDatosAnteriores(Map<String, Object> datosAnteriores) {
		this.datosAnteriores = datosAnteriores;
	}

	public Map<String, Object> getDatosNuevos() {
		return datosNuevos;
	}

	public void setDatosNuevos(Map<String, Object> datosNuevos) {
		this.datosNuevos = datosNuevos;
	}
}
