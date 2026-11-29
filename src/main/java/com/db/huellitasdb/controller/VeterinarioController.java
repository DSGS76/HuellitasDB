package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Veterinario;
import com.db.huellitasdb.repository.VeterinarioRepository;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD de veterinarios (RF-11).
 * DELETE puede ser rechazado por una FK si el profesional ya tiene historial clínico.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 */
@RestController
@RequestMapping(Constants.Veterinario.BASE)
public class VeterinarioController {
    private final VeterinarioRepository repository;

    public VeterinarioController(VeterinarioRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Veterinario> listar() {
        return repository.findAll();
    }

    @GetMapping(Constants.Veterinario.BY_ID)
    public Veterinario buscar(@PathVariable int id) {
        Veterinario veterinario = repository.findById(id);
        if (veterinario == null) throw new ResourceNotFoundException("No existe el veterinario con id " + id);
        return veterinario;
    }

    @PostMapping
    public ResponseEntity<Veterinario> crear(@RequestBody Veterinario veterinario) {
        int id = repository.save(veterinario);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.findById(id));
    }

    @PutMapping(Constants.Veterinario.BY_ID)
    public Veterinario actualizar(@PathVariable int id, @RequestBody Veterinario veterinario) {
        if (repository.update(id, veterinario) == 0) {
            throw new ResourceNotFoundException("No existe el veterinario con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping(Constants.Veterinario.BY_ID)
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe el veterinario con id " + id);
        return ResponseEntity.noContent().build();
    }
}
