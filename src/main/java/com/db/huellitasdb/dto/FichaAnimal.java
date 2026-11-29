package com.db.huellitasdb.dto;

import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.Tratamiento;

import java.util.List;

/**
 * Respuesta compuesta de la ficha pública: datos generales, especie e historial clínico.
 * Las listas pueden estar vacías cuando el animal aún no tiene registros médicos.
 */
public record FichaAnimal(
        Animal animal,
        String especie,
        List<HistorialVacunacion> historialVacunacion,
        List<Tratamiento> tratamientos
) {}
