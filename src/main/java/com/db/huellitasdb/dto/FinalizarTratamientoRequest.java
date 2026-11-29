package com.db.huellitasdb.dto;

import java.time.LocalDate;

/** Fecha opcional de cierre; si se omite, el servicio utiliza la fecha actual. */
public record FinalizarTratamientoRequest(LocalDate fechaFin) {}
