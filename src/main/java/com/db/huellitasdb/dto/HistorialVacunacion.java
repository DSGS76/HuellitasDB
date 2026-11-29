package com.db.huellitasdb.dto;

import java.time.LocalDate;

/**
 * Una fila de v_historial_vacunacion lista para mostrar en la ficha del animal.
 * Evita exponer al frontend los detalles de los JOIN necesarios para construirla.
 */
public record HistorialVacunacion(
        String vacuna,
        String enfermedadPreviene,
        Integer numeroDosis,
        LocalDate fechaAplicacion,
        LocalDate fechaProximaDosis,
        String veterinario
) {}
