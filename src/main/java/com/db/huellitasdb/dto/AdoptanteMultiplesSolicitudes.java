package com.db.huellitasdb.dto;

/**
 * P6: adoptantes con más de una solicitud registrada y cuántas fueron aprobadas.
 * La consulta agrupa por adoptante y filtra con HAVING COUNT(*) > 1.
 */
public record AdoptanteMultiplesSolicitudes(
        Integer idAdoptante,
        String documento,
        String adoptante,
        long totalSolicitudes,
        long aprobadas
) {}
