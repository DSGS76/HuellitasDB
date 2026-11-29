package com.db.huellitasdb.service;

import com.db.huellitasdb.dto.LoginRequest;
import com.db.huellitasdb.dto.LoginResponse;
import com.db.huellitasdb.dto.MensajeResponse;
import com.db.huellitasdb.dto.RegistroRequest;
import com.db.huellitasdb.dto.RegistroVeterinarioRequest;
import com.db.huellitasdb.dto.SesionUsuario;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.model.Adoptante;
import com.db.huellitasdb.model.UsuarioSistema;
import com.db.huellitasdb.model.Veterinario;
import com.db.huellitasdb.repository.AdoptanteRepository;
import com.db.huellitasdb.repository.UsuarioSistemaRepository;
import com.db.huellitasdb.repository.VeterinarioRepository;
import com.db.huellitasdb.security.UsuarioPrincipal;
import com.db.huellitasdb.utils.Constants;
import com.db.huellitasdb.utils.filters.JwtUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

/**
 * Inicio de sesión, autoregistro de adoptantes y solicitud de cuenta de veterinarios.
 *
 * login: AuthenticationManager busca la cuenta (UserDetailsImpl), compara la
 * contraseña con el hash BCrypt y verifica que esté activa; si algo falla lanza
 * una AuthenticationException que GlobalExceptionHandler responde con 401.
 *
 * registro: inserta el adoptante y su cuenta en la MISMA transacción. Si la
 * segunda inserción falla (o el adoptante incumple un CHECK, como la mayoría de
 * edad), PostgreSQL revierte todo y no queda un adoptante sin cuenta.
 */
@Service
public class AuthService {
    private static final int LONGITUD_MINIMA_PASSWORD = 8;

    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AdoptanteRepository adoptanteRepository;
    private final UsuarioSistemaRepository usuarioRepository;
    private final VeterinarioRepository veterinarioRepository;

    public AuthService(AuthenticationManager authenticationManager, PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils, AdoptanteRepository adoptanteRepository,
                       UsuarioSistemaRepository usuarioRepository, VeterinarioRepository veterinarioRepository) {
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.adoptanteRepository = adoptanteRepository;
        this.usuarioRepository = usuarioRepository;
        this.veterinarioRepository = veterinarioRepository;
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null || esVacio(request.correo()) || esVacio(request.password())) {
            throw new BusinessRuleException("Debe indicar correo y contraseña");
        }
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.correo().trim(), request.password()));
        } catch (DisabledException e) {
            // Cuenta inactiva: se explica si espera aprobación o si el coordinador la desactivó.
            UsuarioSistema cuenta = usuarioRepository.findByCorreo(request.correo().trim());
            boolean pendiente = cuenta != null && !Boolean.TRUE.equals(cuenta.getAprobada());
            throw new DisabledException(pendiente
                    ? "Tu cuenta de veterinario aún no ha sido aprobada. Podrás ingresar cuando la coordinación del refugio la revise."
                    : "Tu acceso está desactivado. Comunícate con la coordinación del refugio.", e);
        }
        return respuesta((UsuarioPrincipal) auth.getPrincipal());
    }

    @Transactional
    public LoginResponse registrar(RegistroRequest r) {
        if (r == null || Stream.of(r.documento(), r.nombres(), r.apellidos(), r.telefono(), r.correo(),
                r.direccion(), r.ciudad(), r.tipoVivienda(), r.password()).anyMatch(AuthService::esVacio)
                || r.fechaNacimiento() == null) {
            throw new BusinessRuleException("Todos los campos del registro son obligatorios");
        }
        if (r.password().length() < LONGITUD_MINIMA_PASSWORD) {
            throw new BusinessRuleException("La contraseña debe tener al menos " + LONGITUD_MINIMA_PASSWORD + " caracteres");
        }
        String correo = r.correo().trim().toLowerCase();
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new BusinessRuleException("Ya existe una cuenta con el correo " + correo);
        }

        Adoptante adoptante = new Adoptante(null, r.documento().trim(), r.nombres().trim(), r.apellidos().trim(),
                r.fechaNacimiento(), r.telefono().trim(), correo, r.direccion().trim(), r.ciudad().trim(),
                r.tipoVivienda().trim());
        int idAdoptante = adoptanteRepository.save(adoptante);

        UsuarioSistema usuario = new UsuarioSistema(null, correo, passwordEncoder.encode(r.password()),
                Constants.Roles.PREFIJO + Constants.Roles.ADOPTANTE, true, true, idAdoptante, null);
        usuario.setIdUsuario(usuarioRepository.save(usuario));

        return respuesta(new UsuarioPrincipal(usuario));
    }

    /**
     * Registro público de un veterinario. Crea el veterinario y su cuenta en la
     * misma transacción, pero la cuenta queda INACTIVA (activo = FALSE): no puede
     * iniciar sesión hasta que el coordinador la apruebe. Así nadie puede
     * registrar vacunas o tratamientos solo por crearse una cuenta.
     */
    @Transactional
    public MensajeResponse registrarVeterinario(RegistroVeterinarioRequest r) {
        if (r == null || Stream.of(r.documento(), r.nombres(), r.apellidos(), r.tarjetaProfesional(), r.telefono(),
                r.correo(), r.password()).anyMatch(AuthService::esVacio)) {
            throw new BusinessRuleException("Todos los campos del registro son obligatorios");
        }
        if (r.password().length() < LONGITUD_MINIMA_PASSWORD) {
            throw new BusinessRuleException("La contraseña debe tener al menos " + LONGITUD_MINIMA_PASSWORD + " caracteres");
        }
        String correo = r.correo().trim().toLowerCase();
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new BusinessRuleException("Ya existe una cuenta con el correo " + correo);
        }

        Veterinario veterinario = new Veterinario(null, r.documento().trim(), r.nombres().trim(), r.apellidos().trim(),
                r.tarjetaProfesional().trim().toUpperCase(), r.telefono().trim(), correo);
        int idVeterinario = veterinarioRepository.save(veterinario);

        usuarioRepository.save(new UsuarioSistema(null, correo, passwordEncoder.encode(r.password()),
                Constants.Roles.PREFIJO + Constants.Roles.VETERINARIO, false, false, null, idVeterinario));

        return new MensajeResponse("Recibimos tu solicitud. Podrás ingresar cuando la coordinación del refugio apruebe tu cuenta.");
    }

    private LoginResponse respuesta(UsuarioPrincipal principal) {
        return new LoginResponse(jwtUtils.generateToken(principal), "Bearer",
                jwtUtils.getValidezSegundos(), SesionUsuario.de(principal));
    }

    private static boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
