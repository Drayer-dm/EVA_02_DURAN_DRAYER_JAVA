package cl.ipss.practicas.model.entity;

import org.hibernate.envers.RevisionListener;

import cl.ipss.practicas.config.UsuarioActual;

/**
 * Listener de Envers: al crear cada revisión anota quién hizo el cambio
 * (igual que el AuditorAware).
 *
 * <p>La fecha la pone Envers en hora local y Hibernate la convierte a UTC al
 * guardar ({@code hibernate.jdbc.time_zone=UTC}), así que no se toca aquí.</p>
 */
public class RevisionAuditoriaListener implements RevisionListener {

	@Override
	public void newRevision(Object revisionEntity) {
		RevisionAuditoria revision = (RevisionAuditoria) revisionEntity;
		revision.setUsuario(UsuarioActual.nombre());
	}
}
