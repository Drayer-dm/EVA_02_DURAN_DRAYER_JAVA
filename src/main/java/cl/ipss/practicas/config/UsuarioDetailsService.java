package cl.ipss.practicas.config;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.entity.Usuario;
import cl.ipss.practicas.repository.UsuarioRepository;

/**
 * Carga el usuario desde la BD para el inicio de sesión y lo convierte en un
 * {@link UsuarioAutenticado} (solo ids y textos, sin entidades).
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarios;

	public UsuarioDetailsService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		Usuario usuario = usuarios.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
		return new UsuarioAutenticado(usuario.getId(), usuario.getPersona().getId(), usuario.getUsername(),
				usuario.getPasswordHash(), usuario.getRol(), usuario.getPersona().getNombreCompleto(),
				usuario.getPersona().getNombreCorto(), usuario.isActivo());
	}
}
