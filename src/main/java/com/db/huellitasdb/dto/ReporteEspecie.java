package com.db.huellitasdb.dto;

import java.math.BigDecimal;

public record ReporteEspecie(
        String especie,
        long totalAnimales,
        long disponibles,
        long adoptados,
        BigDecimal promedioDiasEnRefugio
) {}
