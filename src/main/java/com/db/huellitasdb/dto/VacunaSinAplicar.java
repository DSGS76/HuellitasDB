package com.db.huellitasdb.dto;

/** Vacuna del catálogo que todavía no aparece en ninguna aplicación registrada. */
public record VacunaSinAplicar(
        Integer idVacuna,
        String nombre,
        String enfermedadPreviene,
        String especie
) {}
