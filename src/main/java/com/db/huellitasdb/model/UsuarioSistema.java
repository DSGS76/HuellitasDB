package com.db.huellitasdb.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Cuenta de acceso a la aplicación web (tabla usuario_sistema).
 * passwordHash guarda el hash BCrypt, nunca la contraseña en texto plano (RNF-04).
 * idAdoptante o idVeterinario vinculan la cuenta con la persona según el rol;
 * el coordinador y el usuario de reportes no tienen entidad asociada.
 * activo = false impide iniciar sesión; aprobada = false marca a un veterinario
 * registrado desde la web que todavía espera la aprobación del coordinador.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioSistema {
    private Integer idUsuario;
    private String correo;
    private String passwordHash;
    private String rol;
    private Boolean activo;
    private Boolean aprobada;
    private Integer idAdoptante;
    private Integer idVeterinario;
}
