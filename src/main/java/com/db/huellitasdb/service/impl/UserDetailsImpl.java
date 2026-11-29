package com.db.huellitasdb.service.impl;

import com.db.huellitasdb.model.UsuarioSistema;
import com.db.huellitasdb.repository.UsuarioSistemaRepository;
import com.db.huellitasdb.security.UsuarioPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Carga una cuenta de usuario_sistema para Spring Security.
 * Se usa en dos momentos: al iniciar sesión (para comparar la contraseña con
 * el hash BCrypt) y en cada petición con token (para confirmar que la cuenta
 * sigue existiendo y activa).
 */
@Service
public class UserDetailsImpl implements UserDetailsService {

    private final UsuarioSistemaRepository usuarioRepository;

    public UserDetailsImpl(UsuarioSistemaRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /** En esta aplicación el "username" es el correo de la cuenta. */
    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        UsuarioSistema usuario = usuarioRepository.findByCorreo(correo);
        if (usuario == null) {
            throw new UsernameNotFoundException("No existe una cuenta con el correo " + correo);
        }
        return new UsuarioPrincipal(usuario);
    }
}
