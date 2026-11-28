package com.db.huellitasdb.dto;

public record AdopcionMensual(
        int anio,
        int mes,
        String especie,
        long totalAdopciones
) {}
