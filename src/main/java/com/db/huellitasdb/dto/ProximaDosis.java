package com.db.huellitasdb.dto;

import java.time.LocalDate;

/** Alerta de vacunación próxima; diasRestantes se calcula frente a CURRENT_DATE (RF-16). */
public record ProximaDosis(
        Integer idAnimal,
        String animal,
        String especie,
        String vacuna,
        LocalDate fechaProximaDosis,
        int diasRestantes
) {}
