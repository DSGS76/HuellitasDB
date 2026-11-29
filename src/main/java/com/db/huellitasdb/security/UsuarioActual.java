package com.db.huellitasdb.security;

import com.db.huellitasdb.utils.Constants;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * Acceso al usuario autenticado de la petición actual.
 *
 * SecurityConfig decide QUÉ ROL puede usar cada endpoint; esta clase resuelve
 * la parte que depende del DUEÑO del dato: un adoptante solo ve y modifica sus
 * propios datos y solicitudes, y un veterinario registra a su nombre las
 * vacunas y tratamientos. La identidad sale del token, no del JSON del cliente.
 */
@Component
public class UsuarioActual {

    public Optional<UsuarioPrincipal> get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public boolean esAdoptante() {
        return get().map(u -> u.tieneRol(Constants.Roles.ADOPTANTE)).orElse(false);
    }

    public boolean esVeterinario() {
        return get().map(u -> u.tieneRol(Constants.Roles.VETERINARIO)).orElse(false);
    }

    /** Id del adoptante autenticado (solo tiene sentido si esAdoptante()). */
    public Integer idAdoptante() {
        return get().map(UsuarioPrincipal::getIdAdoptante).orElse(null);
    }

    /** Id del veterinario autenticado (solo tiene sentido si esVeterinario()). */
    public Integer idVeterinario() {
        return get().map(UsuarioPrincipal::getIdVeterinario).orElse(null);
    }

    /**
     * Si quien llama es un adoptante, exige que el recurso le pertenezca.
     * Para coordinador u otros roles autorizados no aplica ninguna restricción.
     * Lanza AccessDeniedException, que GlobalExceptionHandler convierte en 403.
     */
    public void verificarDuenoAdoptante(Integer idAdoptanteDelRecurso) {
        if (esAdoptante() && !Objects.equals(idAdoptante(), idAdoptanteDelRecurso)) {
            throw new AccessDeniedException("Solo puede consultar o modificar sus propios datos y solicitudes");
        }
    }
}
