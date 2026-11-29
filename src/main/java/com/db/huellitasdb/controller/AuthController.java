package com.db.huellitasdb.controller;

import com.db.huellitasdb.dto.LoginRequest;
import com.db.huellitasdb.dto.LoginResponse;
import com.db.huellitasdb.dto.MensajeResponse;
import com.db.huellitasdb.dto.RegistroRequest;
import com.db.huellitasdb.dto.RegistroVeterinarioRequest;
import com.db.huellitasdb.dto.SesionUsuario;
import com.db.huellitasdb.security.UsuarioPrincipal;
import com.db.huellitasdb.service.AuthService;
import com.db.huellitasdb.utils.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autenticación de la aplicación web.
 * login y registro son públicos; /yo exige token y devuelve la sesión actual
 * para que la interfaz sepa qué módulo mostrar al recargar la página.
 */
@RestController
@RequestMapping(Constants.Auth.BASE)
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(Constants.Auth.LOGIN)
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** RF-06: una persona se registra como adoptante y queda con sesión iniciada. */
    @PostMapping(Constants.Auth.REGISTRO)
    public ResponseEntity<LoginResponse> registro(@RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    /** Un veterinario solicita su cuenta; queda inactiva hasta que el coordinador la apruebe. */
    @PostMapping(Constants.Auth.REGISTRO_VETERINARIO)
    public ResponseEntity<MensajeResponse> registroVeterinario(@RequestBody RegistroVeterinarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrarVeterinario(request));
    }

    @GetMapping(Constants.Auth.YO)
    public SesionUsuario yo(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return SesionUsuario.de(usuario);
    }
}
