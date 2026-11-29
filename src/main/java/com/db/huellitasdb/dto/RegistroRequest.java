package com.db.huellitasdb.dto;

import java.time.LocalDate;

/**
 * Autoregistro de un adoptante (RF-06) en POST /api/auth/registro.
 * Crea en una sola transacción la fila de adoptante y su cuenta ROLE_ADOPTANTE.
 */
public record RegistroRequest(
        String documento,
        String nombres,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String correo,
        String direccion,
        String ciudad,
        String tipoVivienda,
        String password
) {}
