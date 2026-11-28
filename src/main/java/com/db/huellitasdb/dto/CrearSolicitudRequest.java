package com.db.huellitasdb.dto;

public record CrearSolicitudRequest(
        Integer idAdoptante,
        Integer idAnimal,
        String motivo
) {}
