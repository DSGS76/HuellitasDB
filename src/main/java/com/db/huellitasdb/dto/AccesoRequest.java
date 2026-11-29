package com.db.huellitasdb.dto;

/** Cuerpo de PATCH /api/cuentas/{id}/acceso: true reactiva el acceso, false lo desactiva. */
public record AccesoRequest(Boolean activo) {}
