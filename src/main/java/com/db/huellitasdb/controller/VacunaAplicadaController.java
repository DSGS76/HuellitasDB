package com.db.huellitasdb.controller;

import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.VacunaAplicada;
import com.db.huellitasdb.repository.VacunaAplicadaRepository;
import com.db.huellitasdb.security.UsuarioActual;
import com.db.huellitasdb.service.ClinicaService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Historial de dosis aplicadas.
 * POST y PUT pasan por ClinicaService para validar RN-16 antes de ejecutar SQL;
 * las lecturas y DELETE usan directamente el repositorio.
 * Las rutas se toman de Constants para mantenerlas centralizadas.
 */
@RestController
@RequestMapping(Constants.VacunaAplicada.BASE)
public class VacunaAplicadaController {
    private final VacunaAplicadaRepository repository;
    private final ClinicaService clinicaService;
    private final UsuarioActual usuarioActual;

    public VacunaAplicadaController(VacunaAplicadaRepository repository, ClinicaService clinicaService,
                                    UsuarioActual usuarioActual) {
        this.repository = repository;
        this.clinicaService = clinicaService;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    public List<VacunaAplicada> listar() {
        return repository.findAll();
    }

    @GetMapping(Constants.VacunaAplicada.BY_ID)
    public VacunaAplicada buscar(@PathVariable int id) {
        VacunaAplicada aplicacion = repository.findById(id);
        if (aplicacion == null) throw new ResourceNotFoundException("No existe la aplicación con id " + id);
        return aplicacion;
    }

    @GetMapping(Constants.VacunaAplicada.POR_ANIMAL)
    public List<VacunaAplicada> porAnimal(@PathVariable int idAnimal) {
        return repository.findByAnimal(idAnimal);
    }

    /**
     * RF-13 + RN-16: registra la dosis solo si la vacuna corresponde a la especie.
     * El veterinario responsable es siempre el del token (no se puede firmar a nombre de otro).
     */
    @PostMapping
    public ResponseEntity<VacunaAplicada> crear(@RequestBody VacunaAplicada aplicacion) {
        aplicacion.setIdVeterinario(usuarioActual.idVeterinario());
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicaService.registrarVacuna(aplicacion));
    }

    @PutMapping(Constants.VacunaAplicada.BY_ID)
    public VacunaAplicada actualizar(@PathVariable int id, @RequestBody VacunaAplicada aplicacion) {
        aplicacion.setIdVeterinario(usuarioActual.idVeterinario());
        return clinicaService.actualizarVacuna(id, aplicacion);
    }

    @DeleteMapping(Constants.VacunaAplicada.BY_ID)
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        if (repository.delete(id) == 0) {
            throw new ResourceNotFoundException("No existe la aplicación con id " + id);
        }
        return ResponseEntity.noContent().build();
    }
}
