package com.db.huellitasdb.service;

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

/**
 * Aprobación de las cuentas de veterinario creadas desde el registro público.
 * Solo el coordinador usa estos casos de uso (SecurityConfig: /api/cuentas/**).
 */
@Service
public class CuentaService {
    private static final String ROL_VETERINARIO = Constants.Roles.PREFIJO + Constants.Roles.VETERINARIO;

    private final UsuarioSistemaRepository usuarioRepository;
    private final VeterinarioRepository veterinarioRepository;

    public CuentaService(UsuarioSistemaRepository usuarioRepository, VeterinarioRepository veterinarioRepository) {
        this.usuarioRepository = usuarioRepository;
        this.veterinarioRepository = veterinarioRepository;
    }

    public List<VeterinarioPendiente> veterinariosPendientes() {
        return usuarioRepository.findVeterinariosPendientes();
    }

    /** Activa la cuenta: desde ese momento el veterinario puede iniciar sesión. */
    @Transactional
    public void aprobar(int idUsuario) {
        getPendiente(idUsuario);
        usuarioRepository.activar(idUsuario);
    }

    /**
     * Rechaza el registro: borra la cuenta y el veterinario en una transacción.
     * Solo aplica a cuentas que nunca se aprobaron, así que el veterinario no
     * tiene vacunas ni tratamientos registrados a su nombre.
     */
    @Transactional
    public void rechazar(int idUsuario) {
        UsuarioSistema cuenta = getPendiente(idUsuario);
        usuarioRepository.delete(idUsuario);
        veterinarioRepository.delete(cuenta.getIdVeterinario());
    }

    private UsuarioSistema getPendiente(int idUsuario) {
        UsuarioSistema cuenta = usuarioRepository.findById(idUsuario);
        if (cuenta == null) {
            throw new ResourceNotFoundException("No existe la cuenta con id " + idUsuario);
        }
        if (!ROL_VETERINARIO.equals(cuenta.getRol()) || Boolean.TRUE.equals(cuenta.getActivo())) {
            throw new BusinessRuleException("Esta cuenta no tiene una solicitud de veterinario pendiente");
        }
        return cuenta;
    }
}
