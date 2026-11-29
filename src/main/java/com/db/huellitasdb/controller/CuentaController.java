package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.AccesoRequest;
import com.db.huellitasdb.dto.CuentaAcceso;
import com.db.huellitasdb.dto.VeterinarioPendiente;
import com.db.huellitasdb.service.CuentaService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Cuentas de acceso (solo coordinador): aprobar o rechazar veterinarios
 * registrados desde la web, y desactivar o reactivar el acceso de adoptantes
 * y veterinarios.
 */
@RestController
@RequestMapping(Constants.Cuenta.BASE)
public class CuentaController {
    private final CuentaService service;

    public CuentaController(CuentaService service) {
        this.service = service;
    }

    @GetMapping(Constants.Cuenta.VETERINARIOS_PENDIENTES)
    public List<VeterinarioPendiente> veterinariosPendientes() {
        return service.veterinariosPendientes();
    }

    @PatchMapping(Constants.Cuenta.APROBAR)
    public ResponseEntity<Void> aprobar(@PathVariable int id) {
        service.aprobar(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(Constants.Cuenta.BY_ID)
    public ResponseEntity<Void> rechazar(@PathVariable int id) {
        service.rechazar(id);
        return ResponseEntity.noContent().build();
    }

    /** Estado de acceso de adoptantes y veterinarios, para la columna "Acceso" de Administración. */
    @GetMapping(Constants.Cuenta.ACCESOS)
    public List<CuentaAcceso> accesos() {
        return service.accesos();
    }

    /** Desactiva o reactiva el acceso sin borrar a la persona ni su historial. */
    @PatchMapping(Constants.Cuenta.ACCESO)
    public ResponseEntity<Void> cambiarAcceso(@PathVariable int id, @RequestBody AccesoRequest request) {
        service.cambiarAcceso(id, request == null ? null : request.activo());
        return ResponseEntity.noContent().build();
    }
}
