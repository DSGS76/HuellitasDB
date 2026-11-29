package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Registro histórico de una dosis aplicada (tabla vacuna_aplicada).
 * Relaciona al animal, la vacuna del catálogo y el veterinario responsable.
 * fechaProximaDosis es opcional y sirve para generar alertas de vacunación.
 */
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
