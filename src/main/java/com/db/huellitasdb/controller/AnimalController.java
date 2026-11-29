package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.AnimalCatalogo;
import com.db.huellitasdb.dto.EstadoSaludRequest;
import com.db.huellitasdb.dto.FichaAnimal;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.service.AnimalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints de animales: CRUD administrativo y consultas públicas.
 * Las rutas literales /disponibles y /{id}/ficha son independientes del CRUD.
 * Las reglas de negocio se delegan a AnimalService y las consultas a AnimalRepository.
 */
@RestController
@RequestMapping("/api/animales")
public class AnimalController {
    private final AnimalRepository repository;
    private final AnimalService service;

    public AnimalController(AnimalRepository repository, AnimalService service) {
        this.repository = repository;
        this.service = service;
    }

    @GetMapping
    public List<Animal> listar() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Animal buscar(@PathVariable int id) {
        Animal animal = repository.findById(id);
        if (animal == null) throw new ResourceNotFoundException("No existe el animal con id " + id);
        return animal;
    }

    @PostMapping
    public ResponseEntity<Animal> crear(@RequestBody Animal animal) {
        int id = repository.save(animal);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.findById(id));
    }

    @PutMapping("/{id}")
    public Animal actualizar(@PathVariable int id, @RequestBody Animal animal) {
        if (repository.update(id, animal) == 0) {
            throw new ResourceNotFoundException("No existe el animal con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe el animal con id " + id);
        return ResponseEntity.noContent().build();
    }

    /** RF-04: catálogo público con filtros opcionales por especie, sexo y edad. */
    @GetMapping("/disponibles")
    public List<AnimalCatalogo> disponibles(@RequestParam(required = false) Integer idEspecie,
                                             @RequestParam(required = false) String sexo,
                                             @RequestParam(required = false) Integer edadMin,
                                             @RequestParam(required = false) Integer edadMax) {
        if ((edadMin != null && edadMin < 0) || (edadMax != null && edadMax < 0)
                || (edadMin != null && edadMax != null && edadMin > edadMax)) {
            throw new BusinessRuleException("El rango de edad es inválido");
        }
        return repository.findDisponibles(idEspecie, sexo, edadMin, edadMax);
    }

    /** RF-05: ficha pública con estado de salud, vacunas y tratamientos. */
    @GetMapping("/{id}/ficha")
    public FichaAnimal ficha(@PathVariable int id) {
        return service.getFicha(id);
    }

    /** RF-15: cambio de estado realizado desde el módulo clínico. */
    @PatchMapping("/{id}/estado-salud")
    public Animal cambiarEstadoSalud(@PathVariable int id, @RequestBody EstadoSaludRequest request) {
        return service.cambiarEstadoSalud(id, request.estadoSalud());
    }
}
