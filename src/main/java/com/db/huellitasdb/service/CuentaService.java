package com.db.huellitasdb.service;

import com.db.huellitasdb.dto.CuentaAcceso;
import com.db.huellitasdb.dto.VeterinarioPendiente;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.exception.ResourceNotFoundException;
import com.db.huellitasdb.model.UsuarioSistema;
import com.db.huellitasdb.repository.UsuarioSistemaRepository;
import com.db.huellitasdb.repository.VeterinarioRepository;
import com.db.huellitasdb.utils.Constants;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Gestión de las cuentas de acceso desde Administración (solo coordinador,
 * SecurityConfig: /api/cuentas/**).
 * - Aprobar o rechazar a los veterinarios registrados desde la web.
 * - Desactivar o reactivar el acceso de un adoptante o veterinario. Es la
 *   alternativa a eliminar a una persona con historial: no puede iniciar
 *   sesión, pero sus solicitudes, vacunas y tratamientos se conservan.
 */
@Service
public class CuentaService {
    private static final String ROL_VETERINARIO = Constants.Roles.PREFIJO + Constants.Roles.VETERINARIO;
    private static final Set<String> ROLES_GESTIONABLES =
            Set.of(Constants.Roles.PREFIJO + Constants.Roles.ADOPTANTE, ROL_VETERINARIO);

    private final UsuarioSistemaRepository usuarioRepository;
    private final VeterinarioRepository veterinarioRepository;

    public CuentaService(UsuarioSistemaRepository usuarioRepository, VeterinarioRepository veterinarioRepository) {
        this.usuarioRepository = usuarioRepository;
        this.veterinarioRepository = veterinarioRepository;
    }

    public List<VeterinarioPendiente> veterinariosPendientes() {
        return usuarioRepository.findVeterinariosPendientes();
    }

    public List<CuentaAcceso> accesos() {
        return usuarioRepository.findAccesos();
    }

    /** Aprueba el registro: desde ese momento el veterinario puede iniciar sesión. */
    @Transactional
    public void aprobar(int idUsuario) {
        getPendiente(idUsuario);
        usuarioRepository.aprobar(idUsuario);
    }

    /**
     * Rechaza el registro: borra el veterinario y, por ON DELETE CASCADE, su
     * cuenta. Solo aplica a registros sin aprobar, así que el veterinario no
     * tiene vacunas ni tratamientos registrados a su nombre.
     */
    @Transactional
    public void rechazar(int idUsuario) {
        UsuarioSistema cuenta = getPendiente(idUsuario);
        veterinarioRepository.delete(cuenta.getIdVeterinario());
    }

    /** Desactiva (activo = false) o reactiva el acceso de un adoptante o veterinario. */
    @Transactional
    public void cambiarAcceso(int idUsuario, Boolean activo) {
        if (activo == null) {
            throw new BusinessRuleException("Indique si el acceso queda activo o inactivo");
        }
        UsuarioSistema cuenta = getCuenta(idUsuario);
        if (!ROLES_GESTIONABLES.contains(cuenta.getRol())) {
            throw new BusinessRuleException("Solo se puede cambiar el acceso de adoptantes y veterinarios");
        }
        if (!Boolean.TRUE.equals(cuenta.getAprobada())) {
            throw new BusinessRuleException("Esta cuenta aún no ha sido aprobada: revísela en Cuentas por aprobar");
        }
        usuarioRepository.cambiarActivo(idUsuario, activo);
    }

    private UsuarioSistema getPendiente(int idUsuario) {
        UsuarioSistema cuenta = getCuenta(idUsuario);
        if (!ROL_VETERINARIO.equals(cuenta.getRol()) || Boolean.TRUE.equals(cuenta.getAprobada())) {
            throw new BusinessRuleException("Esta cuenta no tiene una solicitud de veterinario pendiente");
        }
        return cuenta;
    }

    private UsuarioSistema getCuenta(int idUsuario) {
        UsuarioSistema cuenta = usuarioRepository.findById(idUsuario);
        if (cuenta == null) {
            throw new ResourceNotFoundException("No existe la cuenta con id " + idUsuario);
        }
        return cuenta;
    }
}
