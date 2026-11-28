package com.db.huellitasdb.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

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
