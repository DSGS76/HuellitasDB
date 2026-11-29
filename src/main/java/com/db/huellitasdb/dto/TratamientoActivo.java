package com.db.huellitasdb.dto;

import java.time.LocalDate;

/** Consulta de tratamientos sin fechaFin, incluyendo el animal y veterinario responsables. */
public record TratamientoActivo(
        Integer idAnimal,
        String animal,
        String diagnostico,
        String medicamento,
        String veterinario,
        LocalDate fechaInicio
) {}
