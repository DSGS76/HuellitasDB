package com.db.huellitasdb.service;

import com.db.huellitasdb.dto.FichaAnimal;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.TratamientoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Casos de uso relacionados con la ficha y el estado clínico del animal.
 * Se separa del controlador para reunir varias consultas en una sola respuesta
 * y para mantener las validaciones fuera de la capa HTTP.
 */
@Service
public class AnimalService {
    /** Valores permitidos por el CHECK de estado_salud; se validan antes del UPDATE. */
    private static final Set<String> ESTADOS_SALUD = Set.of("Sano", "En tratamiento", "En recuperación", "Crítico");

    private final AnimalRepository animalRepository;
    private final TratamientoRepository tratamientoRepository;

    /** Inyección por constructor: el servicio no crea repositorios por su cuenta. */
    public AnimalService(AnimalRepository animalRepository, TratamientoRepository tratamientoRepository) {
        this.animalRepository = animalRepository;
        this.tratamientoRepository = tratamientoRepository;
    }

    /** RF-05: reúne en una transacción de lectura los datos de tres consultas relacionadas. */
    @Transactional(readOnly = true)
    public FichaAnimal getFicha(int idAnimal) {
        Animal animal = animalRepository.findById(idAnimal);
        if (animal == null) {
            throw new ResourceNotFoundException("No existe el animal con id " + idAnimal);
        }
        return new FichaAnimal(animal, animalRepository.findNombreEspecie(idAnimal),
                animalRepository.findHistorialVacunacion(idAnimal), tratamientoRepository.findByAnimal(idAnimal));
    }

    /** RF-15: valida el valor antes del UPDATE y devuelve el animal ya actualizado. */
    @Transactional
    public Animal cambiarEstadoSalud(int idAnimal, String estadoSalud) {
        if (!ESTADOS_SALUD.contains(estadoSalud)) {
            throw new BusinessRuleException("Estado de salud inválido. Valores: " + ESTADOS_SALUD);
        }
        if (animalRepository.updateEstadoSalud(idAnimal, estadoSalud) == 0) {
            throw new ResourceNotFoundException("No existe el animal con id " + idAnimal);
        }
        return animalRepository.findById(idAnimal);
    }
}
