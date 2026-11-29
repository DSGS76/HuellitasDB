package com.db.huellitasdb.dto;

import java.math.BigDecimal;

/**
 * P5: distribución porcentual de las solicitudes de adopción por estado.
 * El porcentaje se calcula en PostgreSQL con una ventana sobre el total.
 */
public record PorcentajeEstadoSolicitud(
        String estado,
        long total,
        BigDecimal porcentaje
) {}
