package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Vacuna {
    private Integer idVacuna;
    private String nombre;
    private String enfermedadPreviene;
    private Integer idEspecie;
}
