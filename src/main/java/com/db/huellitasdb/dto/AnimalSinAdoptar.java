package com.db.huellitasdb.dto;

import java.time.LocalDate;

/**
 * P10: animales que llevan más de 180 días en el refugio sin ser adoptados.
 * Incluye la especie y el estado actual de adopción para priorizar su gestión.
 */
public record AnimalSinAdoptar(
        Integer idAnimal,
        String animal,
        String especie,
        LocalDate fechaIngreso,
        int diasEnRefugio,
        String estadoAdopcion
) {}
