package com.db.huellitasdb.dto;

/** Resultado del GROUP BY de adopciones aprobadas por año, mes y especie (RF-17). */
public record AdopcionMensual(
        int anio,
        int mes,
        String especie,
        long totalAdopciones
) {}
