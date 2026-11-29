package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.AnimalCatalogo;
import com.db.huellitasdb.dto.EstadoSaludRequest;
import com.db.huellitasdb.dto.FichaAnimal;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.service.AnimalService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints de animales: CRUD administrativo y consultas públicas.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 * Las reglas de negocio se delegan a AnimalService y las consultas a AnimalRepository.
 */
@RestController
@RequestMapping(Constants.Animal.BASE)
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

    @GetMapping(Constants.Animal.BY_ID)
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

    @PutMapping(Constants.Animal.BY_ID)
    public Animal actualizar(@PathVariable int id, @RequestBody Animal animal) {
        if (repository.update(id, animal) == 0) {
            throw new ResourceNotFoundException("No existe el animal con id " + id);
        }
        return repository.findById(id);
    }

    @DeleteMapping(Constants.Animal.BY_ID)
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) throw new ResourceNotFoundException("No existe el animal con id " + id);
        return ResponseEntity.noContent().build();
    }

    /** RF-04: catálogo público con filtros opcionales por especie, sexo y edad. */
    @GetMapping(Constants.Animal.DISPONIBLES)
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
    @GetMapping(Constants.Animal.FICHA)
    public FichaAnimal ficha(@PathVariable int id) {
        return service.getFicha(id);
    }

    /** RF-15: cambio de estado realizado desde el módulo clínico. */
    @PatchMapping(Constants.Animal.ESTADO_SALUD)
    public Animal cambiarEstadoSalud(@PathVariable int id, @RequestBody EstadoSaludRequest request) {
        return service.cambiarEstadoSalud(id, request.estadoSalud());
    }
}
