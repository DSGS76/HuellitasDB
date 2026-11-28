package com.db.huellitasdb.dto;

public record VacunaSinAplicar(
        Integer idVacuna,
        String nombre,
        String enfermedadPreviene,
        String especie
) {}
