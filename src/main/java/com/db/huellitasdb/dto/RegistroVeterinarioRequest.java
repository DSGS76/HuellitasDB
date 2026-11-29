package com.db.huellitasdb.dto;

/**
 * Solicitud de cuenta de un veterinario en POST /api/auth/registro-veterinario.
 * Crea el veterinario y una cuenta inactiva que el coordinador debe aprobar.
 */
public record RegistroVeterinarioRequest(
        String documento,
        String nombres,
        String apellidos,
        String tarjetaProfesional,
        String telefono,
        String correo,
        String password
) {}
