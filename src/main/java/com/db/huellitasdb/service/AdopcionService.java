package com.db.huellitasdb.service;

import com.db.huellitasdb.dto.CancelarSolicitudRequest;
import com.db.huellitasdb.dto.CrearSolicitudRequest;
import com.db.huellitasdb.dto.ResponderSolicitudRequest;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.Adoptante;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.SolicitudAdopcion;
import com.db.huellitasdb.repository.AdoptanteRepository;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.SolicitudAdopcionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

/**
 * Reglas del proceso de adopción.
 * Cada caso de uso es transaccional y combina solicitudes, animales y adoptantes.
 * Los bloqueos FOR UPDATE evitan aprobar o crear procesos concurrentes sobre el
 * mismo recurso; una excepción provoca rollback y evita cambios a medias.
 */
@Service
public class AdopcionService {
    private final SolicitudAdopcionRepository solicitudRepository;
    private final AnimalRepository animalRepository;
    private final AdoptanteRepository adoptanteRepository;

    public AdopcionService(SolicitudAdopcionRepository solicitudRepository, AnimalRepository animalRepository,
                           AdoptanteRepository adoptanteRepository) {
        this.solicitudRepository = solicitudRepository;
        this.animalRepository = animalRepository;
        this.adoptanteRepository = adoptanteRepository;
    }

    /** RF-07: valida mayoría de edad y disponibilidad, y deja el animal En proceso de forma atómica. */
    @Transactional
    public SolicitudAdopcion crear(CrearSolicitudRequest request) {
        if (request == null || request.idAdoptante() == null || request.idAnimal() == null
                || request.motivo() == null || request.motivo().isBlank()) {
            throw new BusinessRuleException("Debe indicar adoptante, animal y motivo de adopción");
        }
        Adoptante adoptante = adoptanteRepository.findById(request.idAdoptante());
        if (adoptante == null) {
            throw new ResourceNotFoundException("No existe el adoptante con id " + request.idAdoptante());
        }
        if (Period.between(adoptante.getFechaNacimiento(), LocalDate.now()).getYears() < 18) {
            throw new BusinessRuleException("El adoptante debe ser mayor de 18 años (RN-10)");
        }
        Animal animal = animalRepository.findByIdForUpdate(request.idAnimal());
        if (animal == null) {
            throw new ResourceNotFoundException("No existe el animal con id " + request.idAnimal());
        }
        if (!"Disponible".equals(animal.getEstadoAdopcion())) {
            throw new BusinessRuleException("Solo se puede solicitar un animal Disponible (RN-11)");
        }
        if (solicitudRepository.existsPendiente(request.idAdoptante(), request.idAnimal())) {
            throw new BusinessRuleException("Ya existe una solicitud pendiente de este adoptante para el animal");
        }
        SolicitudAdopcion solicitud = new SolicitudAdopcion(null, request.idAdoptante(), request.idAnimal(),
                LocalDate.now(), request.motivo().trim(), "Pendiente", null, null);
        int id = solicitudRepository.save(solicitud);
        animalRepository.updateEstadoAdopcion(request.idAnimal(), "En proceso");
        return solicitudRepository.findById(id);
    }

    /** Edita el motivo solo mientras la solicitud siga Pendiente. */
    @Transactional
    public SolicitudAdopcion actualizarMotivo(int id, String motivo) {
        SolicitudAdopcion solicitud = getSolicitud(id, false);
        validarPendiente(solicitud);
        if (motivo == null || motivo.isBlank()) {
            throw new BusinessRuleException("El motivo no puede estar vacío");
        }
        solicitudRepository.updateMotivo(id, motivo.trim());
        return solicitudRepository.findById(id);
    }

    /** RF-10: aprueba/rechaza y sincroniza el estado del animal en la misma transacción. */
    @Transactional
    public SolicitudAdopcion responder(int id, ResponderSolicitudRequest request) {
        if (request == null || !("Aprobada".equals(request.estado()) || "Rechazada".equals(request.estado()))) {
            throw new BusinessRuleException("La respuesta debe tener estado Aprobada o Rechazada");
        }
        SolicitudAdopcion solicitud = getSolicitud(id, true);
        validarPendiente(solicitud);
        Animal animal = animalRepository.findByIdForUpdate(solicitud.getIdAnimal());
        if (animal == null) {
            throw new ResourceNotFoundException("No existe el animal asociado a la solicitud");
        }
        solicitudRepository.responder(id, request.estado(), request.observacion());
        if ("Aprobada".equals(request.estado())) {
            animalRepository.updateEstadoAdopcion(animal.getIdAnimal(), "Adoptado");
            solicitudRepository.rechazarPendientesDelAnimal(animal.getIdAnimal(), id,
                    "El animal fue asignado a otra solicitud aprobada");
        } else {
            liberarAnimalSiNoHayPendientes(animal.getIdAnimal(), id);
        }
        return solicitudRepository.findById(id);
    }

    /** RF-09: solo el adoptante dueño puede cancelar una solicitud pendiente. */
    @Transactional
    public SolicitudAdopcion cancelar(int id, CancelarSolicitudRequest request) {
        SolicitudAdopcion solicitud = getSolicitud(id, true);
        validarPendiente(solicitud);
        if (request == null || !Objects.equals(solicitud.getIdAdoptante(), request.idAdoptante())) {
            throw new BusinessRuleException("La solicitud solo puede ser cancelada por su adoptante");
        }
        Animal animal = animalRepository.findByIdForUpdate(solicitud.getIdAnimal());
        solicitudRepository.responder(id, "Cancelada", request.observacion());
        liberarAnimalSiNoHayPendientes(solicitud.getIdAnimal(), id);
        return solicitudRepository.findById(id);
    }

    /**
     * Elimina una solicitud y, si estaba Pendiente, libera el animal cuando ya
     * no quedan otras solicitudes pendientes sobre él.
     */
    @Transactional
    public void eliminar(int id) {
        SolicitudAdopcion solicitud = getSolicitud(id, true);
        solicitudRepository.delete(id);
        if ("Pendiente".equals(solicitud.getEstado())) {
            liberarAnimalSiNoHayPendientes(solicitud.getIdAnimal(), id);
        }
    }

    /**
     * Recupera la solicitud y falla con 404 si no existe.
     * bloquear=true usa FOR UPDATE para impedir respuestas o cancelaciones simultáneas.
     */
    private SolicitudAdopcion getSolicitud(int id, boolean bloquear) {
        SolicitudAdopcion solicitud = bloquear ? solicitudRepository.findByIdForUpdate(id)
                : solicitudRepository.findById(id);
        if (solicitud == null) {
            throw new ResourceNotFoundException("No existe la solicitud con id " + id);
        }
        return solicitud;
    }

    /** Solo las solicitudes Pendiente pueden editarse, responderse o cancelarse. */
    private void validarPendiente(SolicitudAdopcion solicitud) {
        if (!"Pendiente".equals(solicitud.getEstado())) {
            throw new BusinessRuleException("Solo se puede modificar una solicitud Pendiente");
        }
    }

    /**
     * Devuelve el animal a Disponible solo si ya no existe otra solicitud pendiente.
     * Evita liberar un animal que sigue en proceso con otro adoptante.
     */
    private void liberarAnimalSiNoHayPendientes(int idAnimal, int idSolicitud) {
        if (solicitudRepository.countOtrasPendientes(idAnimal, idSolicitud) == 0) {
            animalRepository.updateEstadoAdopcion(idAnimal, "Disponible");
        }
    }
}
