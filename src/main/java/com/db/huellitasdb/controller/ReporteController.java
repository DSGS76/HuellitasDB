package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.AdopcionMensual;
import com.db.huellitasdb.dto.AdoptanteMultiplesSolicitudes;
import com.db.huellitasdb.dto.AnimalCatalogo;
import com.db.huellitasdb.dto.AnimalSinAdoptar;
import com.db.huellitasdb.dto.PorcentajeEstadoSolicitud;
import com.db.huellitasdb.dto.ProximaDosis;
import com.db.huellitasdb.dto.ReporteEspecie;
import com.db.huellitasdb.dto.TiempoPromedioAdopcion;
import com.db.huellitasdb.dto.TratamientoActivo;
import com.db.huellitasdb.dto.VacunaSinAplicar;
import com.db.huellitasdb.dto.VacunasPorVeterinario;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.ReporteRepository;
import com.db.huellitasdb.utils.Constants;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Panel de reportes administrativos (RF-16 a RF-19 y preguntas de negocio).
 * Todos los endpoints son GET porque estas operaciones no modifican datos.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 */
@RestController
@RequestMapping(Constants.Reporte.BASE)
public class ReporteController {
    private final ReporteRepository reporteRepository;
    private final AnimalRepository animalRepository;

    public ReporteController(ReporteRepository reporteRepository, AnimalRepository animalRepository) {
        this.reporteRepository = reporteRepository;
        this.animalRepository = animalRepository;
    }

    /** P1: total de animales por especie, con disponibles y adoptados. */
    @GetMapping(Constants.Reporte.ESPECIES)
    public List<ReporteEspecie> porEspecies() {
        return reporteRepository.getReporteEspecies();
    }

    /** RF-16: próximas dosis dentro del rango indicado (15 días por defecto). */
    @GetMapping(Constants.Reporte.PROXIMAS_DOSIS)
    public List<ProximaDosis> proximasDosis(@RequestParam(defaultValue = "15") int dias) {
        if (dias < 0 || dias > 365) throw new BusinessRuleException("El rango de días debe estar entre 0 y 365");
        return reporteRepository.getProximasDosis(dias);
    }

    /** RF-17: adopciones aprobadas agrupadas por mes y especie. */
    @GetMapping(Constants.Reporte.ADOPCIONES_MENSUALES)
    public List<AdopcionMensual> adopcionesMensuales(@RequestParam(required = false) Integer anio) {
        return reporteRepository.getAdopcionesMensuales(anio);
    }

    /** RF-18: días promedio entre ingreso y adopción por especie. */
    @GetMapping(Constants.Reporte.TIEMPO_PROMEDIO_ADOPCION)
    public List<TiempoPromedioAdopcion> tiempoPromedioAdopcion() {
        return reporteRepository.getTiempoPromedioAdopcion();
    }

    /** P8: animales disponibles que todavía no tienen ninguna vacuna aplicada. */
    @GetMapping(Constants.Reporte.ANIMALES_SIN_VACUNAS)
    public List<AnimalCatalogo> animalesSinVacunas() {
        return animalRepository.findDisponiblesSinVacunas();
    }

    /** Reporte adicional: vacunas del catálogo que nunca se han aplicado. */
    @GetMapping(Constants.Reporte.VACUNAS_SIN_APLICAR)
    public List<VacunaSinAplicar> vacunasSinAplicar() {
        return reporteRepository.getVacunasSinAplicar();
    }

    /** P9: tratamientos abiertos con diagnóstico y veterinario responsable. */
    @GetMapping(Constants.Reporte.TRATAMIENTOS_ACTIVOS)
    public List<TratamientoActivo> tratamientosActivos() {
        return reporteRepository.getTratamientosActivos();
    }

    /** P4: vacunas aplicadas por veterinario durante el último semestre. */
    @GetMapping(Constants.Reporte.VACUNAS_POR_VETERINARIO)
    public List<VacunasPorVeterinario> vacunasPorVeterinario() {
        return reporteRepository.getVacunasPorVeterinario();
    }

    /** P5: porcentaje de solicitudes de adopción en cada estado. */
    @GetMapping(Constants.Reporte.PORCENTAJE_ESTADOS)
    public List<PorcentajeEstadoSolicitud> porcentajeEstadosSolicitud() {
        return reporteRepository.getPorcentajeEstadosSolicitud();
    }

    /** P6: adoptantes con más de una solicitud y cuántas fueron aprobadas. */
    @GetMapping(Constants.Reporte.ADOPTANTES_MULTIPLES_SOLICITUDES)
    public List<AdoptanteMultiplesSolicitudes> adoptantesMultiplesSolicitudes() {
        return reporteRepository.getAdoptantesMultiplesSolicitudes();
    }

    /** P10: animales con más de 180 días en el refugio sin ser adoptados. */
    @GetMapping(Constants.Reporte.ANIMALES_MAS_180_DIAS)
    public List<AnimalSinAdoptar> animalesMasDe180Dias() {
        return reporteRepository.getAnimalesMasDe180Dias();
    }
}
