package com.db.huellitasdb.dto;

/** Solo permite editar el motivo; los cambios de estado tienen endpoints propios. */
public record ActualizarSolicitudRequest(String motivo) {}
