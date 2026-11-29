package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Vacuna;
import com.db.huellitasdb.repository.VacunaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD del catálogo de vacunas (RF-12).
 * GET /especie/{idEspecie} facilita seleccionar solo vacunas compatibles con un animal.
 */
@RestController
@RequestMapping("/api/vacunas")
public class VacunaController {
    private final VacunaRepository repository;

    public VacunaController(VacunaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Vacuna> listar() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Vacuna buscar(@PathVariable int id) {
        Vacuna vacuna = repository.findById(id);
        if (vacuna == null) throw new ResourceNotFoundException("No existe la vacuna con id " + id);
        return vacuna;
    }

    @GetMapping("/especie/{idEspecie}")
    public List<Vacuna> porEspecie(@PathVariable int idEspecie) {
        return repository.findByEspecie(idEspecie);
    }

    @PostMapping
    public ResponseEntity<Vacuna> crear(@RequestBody Vacuna vacuna) {
        int id = repository.save(vacuna);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.findById(id));
    }

    @PutMapping("/{id}")
    public Vacuna actualizar(@PathVariable int id, @RequestBody Vacuna vacuna) {
        if (repository.update(id, vacuna) == 0) {
            throw new ResourceNotFoundException("No existe la vacuna con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe la vacuna con id " + id);
        return ResponseEntity.noContent().build();
    }
}
