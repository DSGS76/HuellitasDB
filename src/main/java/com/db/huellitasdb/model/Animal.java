package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Animal {
    private Integer idAnimal;
    private String nombre;
    private Integer idEspecie;
    private String raza;
    private String sexo;
    private LocalDate fechaNacimientoAprox;
    private LocalDate fechaIngreso;
    private String estadoSalud;
    private String estadoAdopcion;
    private String descripcion;
    private String urlFoto;
}
