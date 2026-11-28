package com.db.huellitasdb.dto;

import java.time.LocalDate;

public record HistorialVacunacion(
        String vacuna,
        String enfermedadPreviene,
        Integer numeroDosis,
        LocalDate fechaAplicacion,
        LocalDate fechaProximaDosis,
        String veterinario
) {}
