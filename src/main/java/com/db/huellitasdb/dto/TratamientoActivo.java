package com.db.huellitasdb.dto;

import java.time.LocalDate;

public record TratamientoActivo(
        Integer idAnimal,
        String animal,
        String diagnostico,
        String medicamento,
        String veterinario,
        LocalDate fechaInicio
) {}
