package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Elemento del catálogo de vacunas (tabla vacuna).
 * idEspecie determina a qué especie se puede aplicar y permite validar RN-16.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Vacuna {
    private Integer idVacuna;
    private String nombre;
    private String enfermedadPreviene;
    private Integer idEspecie;
}
