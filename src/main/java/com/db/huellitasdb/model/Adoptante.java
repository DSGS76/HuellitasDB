package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Datos de una persona registrada para adoptar (tabla adoptante).
 * El documento y el correo son únicos; la fecha de nacimiento permite validar
 * la mayoría de edad antes de crear una solicitud de adopción.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Adoptante {
    private Integer idAdoptante;
    private String documento;
    private String nombres;
    private String apellidos;
    private LocalDate fechaNacimiento;
    private String telefono;
    private String correo;
    private String direccion;
    private String ciudad;
    private String tipoVivienda;
}
