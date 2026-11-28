package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Veterinario {
    private Integer idVeterinario;
    private String documento;
    private String nombres;
    private String apellidos;
    private String tarjetaProfesional;
    private String telefono;
    private String correo;
}
