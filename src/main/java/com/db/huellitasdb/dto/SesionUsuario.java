package com.db.huellitasdb.dto;

import com.db.huellitasdb.security.UsuarioPrincipal;

/**
 * Datos públicos de la sesión: con ellos la interfaz decide qué módulo mostrar
 * (catálogo, adoptante, clínico o administrativo). Nunca incluye el hash.
 */
public record SesionUsuario(
        String correo,
        String rol,
        Integer idAdoptante,
        Integer idVeterinario
) {
    public static SesionUsuario de(UsuarioPrincipal u) {
        return new SesionUsuario(u.getUsername(), u.getRol(), u.getIdAdoptante(), u.getIdVeterinario());
    }
}
