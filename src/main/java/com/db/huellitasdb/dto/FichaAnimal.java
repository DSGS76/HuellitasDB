package com.db.huellitasdb.dto;

import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.Tratamiento;

import java.util.List;

public record FichaAnimal(
        Animal animal,
        String especie,
        List<HistorialVacunacion> historialVacunacion,
        List<Tratamiento> tratamientos
) {}
