package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.FinalizarTratamientoRequest;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Tratamiento;
import com.db.huellitasdb.repository.TratamientoRepository;
import com.db.huellitasdb.service.ClinicaService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD del historial de tratamientos.
 * POST y /{id}/finalizar son transaccionales porque también pueden modificar
 * el estado de salud del animal; las demás operaciones son CRUD convencional.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 */
@RestController
@RequestMapping(Constants.Tratamiento.BASE)
public class TratamientoController {
    private final TratamientoRepository repository;
    private final ClinicaService clinicaService;

    public TratamientoController(TratamientoRepository repository, ClinicaService clinicaService) {
        this.repository = repository;
        this.clinicaService = clinicaService;
    }

    @GetMapping
    public List<Tratamiento> listar() {
        return repository.findAll();
    }

    @GetMapping(Constants.Tratamiento.BY_ID)
    public Tratamiento buscar(@PathVariable int id) {
        Tratamiento tratamiento = repository.findById(id);
        if (tratamiento == null) throw new ResourceNotFoundException("No existe el tratamiento con id " + id);
        return tratamiento;
    }

    @GetMapping(Constants.Tratamiento.POR_ANIMAL)
    public List<Tratamiento> porAnimal(@PathVariable int idAnimal) {
        return repository.findByAnimal(idAnimal);
    }

    /** RF-14: registra el tratamiento y actualiza el estado de salud en una transacción. */
    @PostMapping
    public ResponseEntity<Tratamiento> crear(@RequestBody Tratamiento tratamiento) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicaService.registrarTratamiento(tratamiento));
    }

    @PutMapping(Constants.Tratamiento.BY_ID)
    public Tratamiento actualizar(@PathVariable int id, @RequestBody Tratamiento tratamiento) {
        if (repository.update(id, tratamiento) == 0) {
            throw new ResourceNotFoundException("No existe el tratamiento con id " + id);
        }
        return repository.findById(id);
    }

    @PatchMapping(Constants.Tratamiento.FINALIZAR)
    public Tratamiento finalizar(@PathVariable int id, @RequestBody(required = false) FinalizarTratamientoRequest request) {
        return clinicaService.finalizarTratamiento(id, request == null ? null : request.fechaFin());
    }

    @DeleteMapping(Constants.Tratamiento.BY_ID)
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) {
            throw new ResourceNotFoundException("No existe el tratamiento con id " + id);
        }
        return ResponseEntity.noContent().build();
    }
}
