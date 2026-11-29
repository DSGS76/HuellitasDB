package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Entidad principal del refugio y representación de la tabla animal.
 * Las fechas se manejan con LocalDate porque en PostgreSQL son columnas DATE.
 * Los campos opcionales del modelo relacional también pueden ser null en Java.
 */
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
