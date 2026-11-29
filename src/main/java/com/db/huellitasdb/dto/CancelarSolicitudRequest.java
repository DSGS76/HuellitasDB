package com.db.huellitasdb.dto;

/**
 * Solicitud de cancelación hecha por un adoptante.
 * idAdoptante permite comprobar que sea el dueño de la solicitud.
 */
public record CancelarSolicitudRequest(
        Integer idAdoptante,
        String observacion
) {}
