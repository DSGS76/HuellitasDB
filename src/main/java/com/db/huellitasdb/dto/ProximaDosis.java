package com.db.huellitasdb.dto;

import java.time.LocalDate;

public record ProximaDosis(
        Integer idAnimal,
        String animal,
        String especie,
        String vacuna,
        LocalDate fechaProximaDosis,
        int diasRestantes
) {}
