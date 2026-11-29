package com.db.huellitasdb.dto;

import java.time.LocalDateTime;

/**
 * Formato uniforme de error para que la interfaz pueda mostrar el mensaje de la API.
 * ruta identifica el endpoint que produjo el problema.
 */
public record ApiError(
        LocalDateTime fecha,
        int estado,
        String error,
        String mensaje,
        String ruta
) {}
