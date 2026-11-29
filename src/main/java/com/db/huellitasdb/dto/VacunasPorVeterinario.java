package com.db.huellitasdb.dto;

/**
 * P4: cantidad de vacunas aplicadas por cada veterinario en el último semestre.
 * Se usa LEFT JOIN para incluir también a los profesionales sin aplicaciones.
 */
public record VacunasPorVeterinario(
        Integer idVeterinario,
        String veterinario,
        long totalVacunas
) {}
