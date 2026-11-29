package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Proceso de adopción que relaciona un adoptante con un animal.
 * Mientras está Pendiente no tiene fechaRespuesta; al aprobarse, rechazarse
 * o cancelarse, el servicio registra la fecha y actualiza el estado del animal.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudAdopcion {
    private Integer idSolicitud;
    private Integer idAdoptante;
    private Integer idAnimal;
    private LocalDate fechaSolicitud;
    private String motivo;
    private String estado;
    private LocalDate fechaRespuesta;
    private String observacion;
}
