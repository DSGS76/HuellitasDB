package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VacunaAplicada {
    private Integer idAplicacion;
    private Integer idAnimal;
    private Integer idVacuna;
    private Integer idVeterinario;
    private LocalDate fechaAplicacion;
    private Integer numeroDosis;
    private LocalDate fechaProximaDosis;
}
