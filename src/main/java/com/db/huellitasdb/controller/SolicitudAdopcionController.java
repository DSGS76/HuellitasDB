package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.ActualizarSolicitudRequest;
import com.db.huellitasdb.dto.CancelarSolicitudRequest;
import com.db.huellitasdb.dto.CrearSolicitudRequest;
import com.db.huellitasdb.dto.ResponderSolicitudRequest;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.SolicitudAdopcion;
import com.db.huellitasdb.repository.SolicitudAdopcionRepository;
import com.db.huellitasdb.service.AdopcionService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Gestión del proceso de adopción (RF-07 a RF-10).
 * PUT solo edita el motivo. Aprobar, rechazar y cancelar tienen rutas PATCH
 * específicas para impedir que un cliente cambie estados sin pasar por las reglas.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 */
@RestController
@RequestMapping(Constants.SolicitudAdopcion.BASE)
public class SolicitudAdopcionController {
    private final SolicitudAdopcionRepository repository;
    private final AdopcionService service;

    public SolicitudAdopcionController(SolicitudAdopcionRepository repository, AdopcionService service) {
        this.repository = repository;
        this.service = service;
    }

    @GetMapping
    public List<SolicitudAdopcion> listar() {
        return repository.findAll();
    }

    @GetMapping(Constants.SolicitudAdopcion.BY_ID)
    public SolicitudAdopcion buscar(@PathVariable int id) {
        SolicitudAdopcion solicitud = repository.findById(id);
        if (solicitud == null) throw new ResourceNotFoundException("No existe la solicitud con id " + id);
        return solicitud;
    }

    /** RF-08: historial de solicitudes de un adoptante. */
    @GetMapping(Constants.SolicitudAdopcion.POR_ADOPTANTE)
    public List<SolicitudAdopcion> porAdoptante(@PathVariable int idAdoptante) {
        return repository.findByAdoptante(idAdoptante);
    }

    @PostMapping
    public ResponseEntity<SolicitudAdopcion> crear(@RequestBody CrearSolicitudRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @PutMapping(Constants.SolicitudAdopcion.BY_ID)
    public SolicitudAdopcion actualizar(@PathVariable int id, @RequestBody ActualizarSolicitudRequest request) {
        return service.actualizarMotivo(id, request.motivo());
    }

    @PatchMapping(Constants.SolicitudAdopcion.RESPUESTA)
    public SolicitudAdopcion responder(@PathVariable int id, @RequestBody ResponderSolicitudRequest request) {
        return service.responder(id, request);
    }

    @PatchMapping(Constants.SolicitudAdopcion.CANCELAR)
    public SolicitudAdopcion cancelar(@PathVariable int id, @RequestBody CancelarSolicitudRequest request) {
        return service.cancelar(id, request);
    }

    @DeleteMapping(Constants.SolicitudAdopcion.BY_ID)
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
