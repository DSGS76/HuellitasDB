package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.VeterinarioPendiente;
import com.db.huellitasdb.service.CuentaService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Cuentas de veterinario pendientes de aprobación (solo coordinador).
 * Aprobar activa la cuenta; rechazar elimina la cuenta y el veterinario.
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
}
