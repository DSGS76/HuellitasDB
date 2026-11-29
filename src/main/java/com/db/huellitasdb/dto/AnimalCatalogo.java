package com.db.huellitasdb.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Proyección pública del catálogo de animales disponibles.
 * Combina columnas de animal y especie e incluye la edad calculada por PostgreSQL.
 */
public record AnimalCatalogo(
        Integer idAnimal,
        String nombre,
        String especie,
        String raza,
        String sexo,
        BigDecimal edadAnios,
        LocalDate fechaIngreso,
        String estadoSalud,
        String descripcion,
        String urlFoto
) {}
