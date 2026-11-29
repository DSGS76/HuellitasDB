package com.db.huellitasdb.dto;

/**
 * Estado de acceso de la cuenta de un adoptante o veterinario, para mostrarlo
 * en Administración junto a la persona (nunca incluye el hash de la contraseña).
 */
public record CuentaAcceso(
        Integer idUsuario,
        String correo,
        String rol,
        Boolean activo,
        Boolean aprobada,
        Integer idAdoptante,
        Integer idVeterinario
) {}
