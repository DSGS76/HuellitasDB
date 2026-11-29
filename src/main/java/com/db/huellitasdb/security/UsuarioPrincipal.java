package com.db.huellitasdb.security;

import com.db.huellitasdb.model.UsuarioSistema;
import com.db.huellitasdb.utils.Constants;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Usuario autenticado tal como lo ve Spring Security.
 * Además del correo y el rol, guarda idAdoptante e idVeterinario para que los
 * controladores tomen la identidad del token y no del JSON que envía el cliente.
 */
public class UsuarioPrincipal implements UserDetails {
    private final Integer idUsuario;
    private final String correo;
    private final String passwordHash;
    private final String rol;
    private final boolean activo;
    private final Integer idAdoptante;
    private final Integer idVeterinario;

    public UsuarioPrincipal(UsuarioSistema u) {
        this.idUsuario = u.getIdUsuario();
        this.correo = u.getCorreo();
        this.passwordHash = u.getPasswordHash();
        this.rol = u.getRol();
        this.activo = Boolean.TRUE.equals(u.getActivo());
        this.idAdoptante = u.getIdAdoptante();
        this.idVeterinario = u.getIdVeterinario();
    }

    /** El rol ya viene con el prefijo ROLE_ desde la base de datos (ej. ROLE_ADOPTANTE). */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(rol));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return correo;
    }

    /** Una cuenta con activo = FALSE no puede iniciar sesión ni usar su token. */
    @Override
    public boolean isEnabled() {
        return activo;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public String getRol() {
        return rol;
    }

    public Integer getIdAdoptante() {
        return idAdoptante;
    }

    public Integer getIdVeterinario() {
        return idVeterinario;
    }

    public boolean tieneRol(String rolSinPrefijo) {
        return (Constants.Roles.PREFIJO + rolSinPrefijo).equals(rol);
    }
}
