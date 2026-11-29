package com.db.huellitasdb.dto;

import java.math.BigDecimal;

/** Promedio de días entre el ingreso al refugio y la adopción, agrupado por especie (RF-18). */
public record TiempoPromedioAdopcion(
        String especie,
        long totalAdopciones,
        BigDecimal promedioDias
) {}
