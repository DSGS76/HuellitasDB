package com.db.huellitasdb.dto;

/**
 * Veterinario que se registró desde la web y espera la aprobación del
 * coordinador (cuenta con activo = FALSE en usuario_sistema).
 */
public record VeterinarioPendiente(
        Integer idUsuario,
        String correo,
        Integer idVeterinario,
        String documento,
        String nombres,
        String apellidos,
        String tarjetaProfesional,
        String telefono
) {}
