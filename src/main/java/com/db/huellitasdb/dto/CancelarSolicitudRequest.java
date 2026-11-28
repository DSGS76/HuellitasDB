package com.db.huellitasdb.dto;

public record CancelarSolicitudRequest(
        Integer idAdoptante,
        String observacion
) {}
