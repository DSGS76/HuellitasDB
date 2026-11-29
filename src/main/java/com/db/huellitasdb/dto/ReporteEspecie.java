package com.db.huellitasdb.dto;

import java.math.BigDecimal;

/** Fila de v_reporte_especie con totales y promedio calculados en PostgreSQL. */
public record ReporteEspecie(
        String especie,
        long totalAnimales,
        long disponibles,
        long adoptados,
        BigDecimal promedioDiasEnRefugio
) {}
