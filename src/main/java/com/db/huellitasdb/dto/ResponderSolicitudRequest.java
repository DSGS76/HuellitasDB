package com.db.huellitasdb.dto;

/**
 * Decisión del coordinador sobre una solicitud pendiente.
 * estado solamente admite Aprobada o Rechazada; Cancelada usa otro endpoint.
 */
public record ResponderSolicitudRequest(
        String estado,
        String observacion
) {}
