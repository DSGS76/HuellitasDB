package com.db.huellitasdb.dto;

/** Cuerpo del cambio de estado clínico; el servicio valida los cuatro valores permitidos. */
public record EstadoSaludRequest(String estadoSalud) {}
