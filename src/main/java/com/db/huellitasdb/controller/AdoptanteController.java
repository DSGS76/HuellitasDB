package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Adoptante;
import com.db.huellitasdb.repository.AdoptanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Registro y administración de adoptantes (RF-06).
 * Incluye una consulta con subconsultas para saber quiénes solicitaron una especie.
 */
@RestController
@RequestMapping("/api/adoptantes")
public class AdoptanteController {
    private final AdoptanteRepository repository;

    public AdoptanteController(AdoptanteRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Adoptante> listar() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Adoptante buscar(@PathVariable int id) {
        Adoptante adoptante = repository.findById(id);
        if (adoptante == null) throw new ResourceNotFoundException("No existe el adoptante con id " + id);
        return adoptante;
    }

    @PostMapping
    public ResponseEntity<Adoptante> crear(@RequestBody Adoptante adoptante) {
        int id = repository.save(adoptante);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.findById(id));
    }

    @PutMapping("/{id}")
    public Adoptante actualizar(@PathVariable int id, @RequestBody Adoptante adoptante) {
        if (repository.update(id, adoptante) == 0) {
            throw new ResourceNotFoundException("No existe el adoptante con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe el adoptante con id " + id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/por-especie-solicitada")
    public List<Adoptante> porEspecieSolicitada(@RequestParam String especie) {
        return repository.findByEspecieSolicitada(especie);
    }
}
