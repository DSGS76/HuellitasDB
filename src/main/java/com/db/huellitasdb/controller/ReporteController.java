package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.AdopcionMensual;
import com.db.huellitasdb.dto.AnimalCatalogo;
import com.db.huellitasdb.dto.ProximaDosis;
import com.db.huellitasdb.dto.ReporteEspecie;
import com.db.huellitasdb.dto.TiempoPromedioAdopcion;
import com.db.huellitasdb.dto.TratamientoActivo;
import com.db.huellitasdb.dto.VacunaSinAplicar;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.ReporteRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Panel de reportes administrativos (RF-16 a RF-19 y preguntas de negocio).
 * Todos los endpoints son GET porque estas operaciones no modifican datos.
 * Los DTO de respuesta contienen únicamente las columnas necesarias para la interfaz.
 */
@RestController
@RequestMapping("/api/reportes")
public class ReporteController {
    private final ReporteRepository reporteRepository;
    private final AnimalRepository animalRepository;

    public ReporteController(ReporteRepository reporteRepository, AnimalRepository animalRepository) {
        this.reporteRepository = reporteRepository;
        this.animalRepository = animalRepository;
    }

    @GetMapping("/especies")
    public List<ReporteEspecie> porEspecies() {
        return reporteRepository.getReporteEspecies();
    }

    /** RF-16: próximas dosis dentro del rango indicado (15 días por defecto). */
    @GetMapping("/proximas-dosis")
    public List<ProximaDosis> proximasDosis(@RequestParam(defaultValue = "15") int dias) {
        if (dias < 0 || dias > 365) throw new BusinessRuleException("El rango de días debe estar entre 0 y 365");
        return reporteRepository.getProximasDosis(dias);
    }

    /** RF-17: adopciones aprobadas agrupadas por mes y especie. */
    @GetMapping("/adopciones-mensuales")
    public List<AdopcionMensual> adopcionesMensuales(@RequestParam(required = false) Integer anio) {
        return reporteRepository.getAdopcionesMensuales(anio);
    }

    /** RF-18: días promedio entre ingreso y adopción por especie. */
    @GetMapping("/tiempo-promedio-adopcion")
    public List<TiempoPromedioAdopcion> tiempoPromedioAdopcion() {
        return reporteRepository.getTiempoPromedioAdopcion();
    }

    @GetMapping("/animales-sin-vacunas")
    public List<AnimalCatalogo> animalesSinVacunas() {
        return animalRepository.findDisponiblesSinVacunas();
    }

    @GetMapping("/vacunas-sin-aplicar")
    public List<VacunaSinAplicar> vacunasSinAplicar() {
        return reporteRepository.getVacunasSinAplicar();
    }

    @GetMapping("/tratamientos-activos")
    public List<TratamientoActivo> tratamientosActivos() {
        return reporteRepository.getTratamientosActivos();
    }
}
