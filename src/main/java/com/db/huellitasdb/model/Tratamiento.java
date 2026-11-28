package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Tratamiento {
    private Integer idTratamiento;
    private Integer idAnimal;
    private Integer idVeterinario;
    private String diagnostico;
    private String medicamento;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
}
