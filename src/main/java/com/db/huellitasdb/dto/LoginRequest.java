package com.db.huellitasdb.dto;

/** Credenciales enviadas a POST /api/auth/login. */
public record LoginRequest(
        String correo,
        String password
) {}
