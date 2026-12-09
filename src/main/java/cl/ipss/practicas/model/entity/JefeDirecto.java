package cl.ipss.practicas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Supervisor de la práctica dentro de la empresa. Puede no tener RUT.
 */
@Entity
@Table(name = "jefe_directo")
@DiscriminatorValue("JEFE_DIRECTO")
@PrimaryKeyJoinColumn(name = "id")
public class JefeDirecto extends Persona {

	@NotNull(message = "La empresa es obligatoria")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "empresa_id", nullable = false)
	private Empresa empresa;

	@NotBlank(message = "El cargo es obligatorio")
	@Size(max = 100, message = "El cargo no puede superar los 100 caracteres")
	@Column(name = "cargo", nullable = false, length = 100)
	private String cargo;

	/** El jefe directo es la excepción: su RUT es opcional. */
	@Override
	protected boolean requiereRut() {
		return false;
	}

	public Empresa getEmpresa() {
		return empresa;
	}

	public void setEmpresa(Empresa empresa) {
		this.empresa = empresa;
	}

	public String getCargo() {
		return cargo;
	}

	public void setCargo(String cargo) {
		this.cargo = cargo;
	}
}
