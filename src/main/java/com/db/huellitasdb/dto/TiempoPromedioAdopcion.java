package com.db.huellitasdb.dto;

import java.math.BigDecimal;

public record TiempoPromedioAdopcion(
        String especie,
        long totalAdopciones,
        BigDecimal promedioDias
) {}
