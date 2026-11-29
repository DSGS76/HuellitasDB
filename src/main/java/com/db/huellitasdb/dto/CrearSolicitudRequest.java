package com.db.huellitasdb.dto;

/**
 * Datos mínimos aceptados al crear una solicitud.
 * El estado y las fechas no vienen del cliente: el backend los controla.
 */
public record CrearSolicitudRequest(
        Integer idAdoptante,
        Integer idAnimal,
        String motivo
) {}
