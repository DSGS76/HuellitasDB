package com.db.huellitasdb.service;

import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.Tratamiento;
import com.db.huellitasdb.model.Vacuna;
import com.db.huellitasdb.model.VacunaAplicada;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.TratamientoRepository;
import com.db.huellitasdb.repository.VacunaAplicadaRepository;
import com.db.huellitasdb.repository.VacunaRepository;
import com.db.huellitasdb.repository.VeterinarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Casos de uso del módulo veterinario.
 * Las operaciones @Transactional garantizan que el historial clínico y el estado
 * del animal queden sincronizados: si algo falla, PostgreSQL revierte todo.
 */
@Service
public class ClinicaService {
    private final AnimalRepository animalRepository;
    private final VacunaRepository vacunaRepository;
    private final VeterinarioRepository veterinarioRepository;
    private final VacunaAplicadaRepository vacunaAplicadaRepository;
    private final TratamientoRepository tratamientoRepository;

    public ClinicaService(AnimalRepository animalRepository, VacunaRepository vacunaRepository,
                          VeterinarioRepository veterinarioRepository,
                          VacunaAplicadaRepository vacunaAplicadaRepository,
                          TratamientoRepository tratamientoRepository) {
        this.animalRepository = animalRepository;
        this.vacunaRepository = vacunaRepository;
        this.veterinarioRepository = veterinarioRepository;
        this.vacunaAplicadaRepository = vacunaAplicadaRepository;
        this.tratamientoRepository = tratamientoRepository;
    }

    /** RF-13: verifica las tres FK y la compatibilidad de especies antes del INSERT. */
    @Transactional
    public VacunaAplicada registrarVacuna(VacunaAplicada aplicacion) {
        validarAplicacion(aplicacion);
        int id = vacunaAplicadaRepository.save(aplicacion);
        return vacunaAplicadaRepository.findById(id);
    }

    /**
     * Actualiza una dosis existente. Primero comprueba que el registro exista y
     * luego repite las validaciones de FK y especie antes de ejecutar el UPDATE.
     */
    @Transactional
    public VacunaAplicada actualizarVacuna(int id, VacunaAplicada aplicacion) {
        if (vacunaAplicadaRepository.findById(id) == null) {
            throw new ResourceNotFoundException("No existe la aplicación de vacuna con id " + id);
        }
        validarAplicacion(aplicacion);
        vacunaAplicadaRepository.update(id, aplicacion);
        return vacunaAplicadaRepository.findById(id);
    }

    /** RF-14: un tratamiento abierto también cambia el animal a En tratamiento. */
    @Transactional
    public Tratamiento registrarTratamiento(Tratamiento tratamiento) {
        Animal animal = getAnimal(tratamiento.getIdAnimal());
        validarVeterinario(tratamiento.getIdVeterinario());
        int id = tratamientoRepository.save(tratamiento);
        if (tratamiento.getFechaFin() == null) {
            animalRepository.updateEstadoSalud(animal.getIdAnimal(), "En tratamiento");
        }
        return tratamientoRepository.findById(id);
    }

    /**
     * Cierra un tratamiento. Si ya no queda ninguno activo para ese animal,
     * cambia su salud a En recuperación dentro de la misma transacción.
     */
    @Transactional
    public Tratamiento finalizarTratamiento(int id, LocalDate fechaFin) {
        Tratamiento tratamiento = tratamientoRepository.findById(id);
        if (tratamiento == null) {
            throw new ResourceNotFoundException("No existe el tratamiento con id " + id);
        }
        LocalDate fin = fechaFin == null ? LocalDate.now() : fechaFin;
        if (fin.isBefore(tratamiento.getFechaInicio())) {
            throw new BusinessRuleException("La fecha de finalización no puede ser anterior al inicio");
        }
        tratamientoRepository.finalizar(id, fin);
        if (tratamientoRepository.countActivosByAnimal(tratamiento.getIdAnimal()) == 0) {
            animalRepository.updateEstadoSalud(tratamiento.getIdAnimal(), "En recuperación");
        }
        return tratamientoRepository.findById(id);
    }

    /**
     * Valida RN-15 (animal, vacuna y veterinario existentes) y RN-16 (la vacuna
     * pertenece a la especie del animal) antes de guardar una aplicación.
     */
    private void validarAplicacion(VacunaAplicada aplicacion) {
        Animal animal = getAnimal(aplicacion.getIdAnimal());
        Vacuna vacuna = vacunaRepository.findById(aplicacion.getIdVacuna());
        if (vacuna == null) {
            throw new ResourceNotFoundException("No existe la vacuna con id " + aplicacion.getIdVacuna());
        }
        validarVeterinario(aplicacion.getIdVeterinario());
        if (!animal.getIdEspecie().equals(vacuna.getIdEspecie())) {
            throw new BusinessRuleException("La vacuna no corresponde a la especie del animal (RN-16)");
        }
    }

    /** Recupera el animal o lanza 404; también rechaza un id nulo enviado por el cliente. */
    private Animal getAnimal(Integer id) {
        if (id == null) {
            throw new BusinessRuleException("Debe indicar el animal");
        }
        Animal animal = animalRepository.findById(id);
        if (animal == null) {
            throw new ResourceNotFoundException("No existe el animal con id " + id);
        }
        return animal;
    }

    /** Verifica que el veterinario exista antes de asociarlo a un registro clínico. */
    private void validarVeterinario(Integer id) {
        if (id == null || veterinarioRepository.findById(id) == null) {
            throw new ResourceNotFoundException("No existe el veterinario con id " + id);
        }
    }
}
