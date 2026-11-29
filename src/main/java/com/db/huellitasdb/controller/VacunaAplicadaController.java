package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.VacunaAplicada;
import com.db.huellitasdb.repository.VacunaAplicadaRepository;
import com.db.huellitasdb.service.ClinicaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Historial de dosis aplicadas.
 * POST y PUT pasan por ClinicaService para validar RN-16 antes de ejecutar SQL;
 * las lecturas y DELETE usan directamente el repositorio.
 */
@RestController
@RequestMapping("/api/vacunas-aplicadas")
public class VacunaAplicadaController {
    private final VacunaAplicadaRepository repository;
    private final ClinicaService clinicaService;

    public VacunaAplicadaController(VacunaAplicadaRepository repository, ClinicaService clinicaService) {
        this.repository = repository;
        this.clinicaService = clinicaService;
    }

    @GetMapping
    public List<VacunaAplicada> listar() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public VacunaAplicada buscar(@PathVariable int id) {
        VacunaAplicada aplicacion = repository.findById(id);
        if (aplicacion == null) throw new ResourceNotFoundException("No existe la aplicación con id " + id);
        return aplicacion;
    }

    @GetMapping("/animal/{idAnimal}")
    public List<VacunaAplicada> porAnimal(@PathVariable int idAnimal) {
        return repository.findByAnimal(idAnimal);
    }

    /** RF-13 + RN-16: registra la dosis solo si la vacuna corresponde a la especie. */
    @PostMapping
    public ResponseEntity<VacunaAplicada> crear(@RequestBody VacunaAplicada aplicacion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicaService.registrarVacuna(aplicacion));
    }

    @PutMapping("/{id}")
    public VacunaAplicada actualizar(@PathVariable int id, @RequestBody VacunaAplicada aplicacion) {
        return clinicaService.actualizarVacuna(id, aplicacion);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) {
            throw new ResourceNotFoundException("No existe la aplicación con id " + id);
        }
        return ResponseEntity.noContent().build();
    }
}
