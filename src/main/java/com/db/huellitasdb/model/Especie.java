package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Representa una fila de la tabla especie.
 * Los nombres Java usan camelCase y los repositorios los convierten a snake_case.
 * Lombok genera los getters, setters y constructores para evitar código repetitivo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Especie {
    private Integer idEspecie;
    private String nombreEspecie;
}
