package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Especie;
import com.db.huellitasdb.repository.EspecieRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD REST de especies: GET lista/id, POST, PUT y DELETE.
 * El controlador traduce el resultado del repositorio a códigos HTTP; no contiene SQL.
 */
@RestController
@RequestMapping("/api/especies")
public class EspecieController {
    private final EspecieRepository repository;

    public EspecieController(EspecieRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Especie> listar() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Especie buscar(@PathVariable int id) {
        Especie especie = repository.findById(id);
        if (especie == null) throw new ResourceNotFoundException("No existe la especie con id " + id);
        return especie;
    }

    @PostMapping
    public ResponseEntity<Especie> crear(@RequestBody Especie especie) {
        int id = repository.save(especie);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.findById(id));
    }

    @PutMapping("/{id}")
    public Especie actualizar(@PathVariable int id, @RequestBody Especie especie) {
        if (repository.update(id, especie) == 0) {
            throw new ResourceNotFoundException("No existe la especie con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe la especie con id " + id);
        return ResponseEntity.noContent().build();
    }
}
