package com.db.huellitasdb.dto;

/**
 * Respuesta de login y registro. El cliente envía el token en cada petición
 * protegida con el encabezado: Authorization: Bearer <token>.
 */
public record LoginResponse(
        String token,
        String tipo,
        long expiraEnSegundos,
        SesionUsuario usuario
) {}
