package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Adoptante;
import com.db.huellitasdb.repository.AdoptanteRepository;
import com.db.huellitasdb.security.UsuarioActual;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Registro y administración de adoptantes (RF-06).
 * Incluye una consulta con subconsultas para saber quiénes solicitaron una especie.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 */
@RestController
@RequestMapping(Constants.Adoptante.BASE)
public class AdoptanteController {
    private final AdoptanteRepository repository;
    private final UsuarioActual usuarioActual;

    public AdoptanteController(AdoptanteRepository repository, UsuarioActual usuarioActual) {
        this.repository = repository;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    public List<Adoptante> listar() {
        return repository.findAll();
    }

    /** El coordinador consulta cualquier adoptante; un adoptante, solo su propio perfil. */
    @GetMapping(Constants.Adoptante.BY_ID)
    public Adoptante buscar(@PathVariable int id) {
        usuarioActual.verificarDuenoAdoptante(id);
        Adoptante adoptante = repository.findById(id);
        if (adoptante == null) throw new ResourceNotFoundException("No existe el adoptante con id " + id);
        return adoptante;
    }

    @PostMapping
    public ResponseEntity<Adoptante> crear(@RequestBody Adoptante adoptante) {
        int id = repository.save(adoptante);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.findById(id));
    }

    @PutMapping(Constants.Adoptante.BY_ID)
    public Adoptante actualizar(@PathVariable int id, @RequestBody Adoptante adoptante) {
        usuarioActual.verificarDuenoAdoptante(id);
        if (repository.update(id, adoptante) == 0) {
            throw new ResourceNotFoundException("No existe el adoptante con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping(Constants.Adoptante.BY_ID)
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe el adoptante con id " + id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(Constants.Adoptante.POR_ESPECIE_SOLICITADA)
    public List<Adoptante> porEspecieSolicitada(@RequestParam String especie) {
        return repository.findByEspecieSolicitada(especie);
    }
}
