package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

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
