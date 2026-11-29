package com.db.huellitasdb.exception;

import com.db.huellitasdb.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Punto central de traducción de excepciones a respuestas JSON.
 * Evita repetir try/catch en todos los controladores y asegura que la interfaz
 * siempre reciba estado, mensaje y ruta con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> notFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> businessRule(BusinessRuleException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    /**
     * Violación de una restricción de PostgreSQL (CHECK, UNIQUE, FOREIGN KEY, NOT NULL).
     * MensajesRestriccion indica qué dato corregir según el nombre de la restricción;
     * si no la reconoce, se usa un mensaje general según el SQLSTATE.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        Throwable causa = ex.getMostSpecificCause();
        String detalle = causa == null ? ex.getMessage() : causa.getMessage();
        String estado = causa instanceof SQLException sql ? sql.getSQLState() : "";
        boolean eliminacion = "DELETE".equalsIgnoreCase(request.getMethod());
        String mensaje = MensajesRestriccion.para(detalle, eliminacion).orElseGet(() -> switch (estado) {
            case "23503" -> eliminacion
                    ? "No se puede eliminar porque hay otros registros que dependen de este"
                    : "Uno de los datos hace referencia a un registro que no existe";
            case "23505" -> "Ya existe un registro con esos datos y no se puede repetir";
            case "23502" -> "Falta un dato obligatorio" + columna(detalle);
            default -> "Los datos enviados no cumplen las reglas de la base de datos";
        });
        return build(HttpStatus.CONFLICT, mensaje, request);
    }

    /** Nombre de la columna en un error NOT NULL, con comillas "x" o «x» según el idioma del servidor. */
    private static String columna(String detalle) {
        Matcher m = COLUMNA.matcher(detalle == null ? "" : detalle);
        return m.find() ? ": " + m.group(1).replace('_', ' ') : "";
    }

    private static final Pattern COLUMNA = Pattern.compile("(?:column|columna) [\"«]([a-z_]+)[\"»]");

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> badRequest(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "La petición contiene datos ausentes o con un formato inválido", request);
    }

    /** Login fallido: correo inexistente o contraseña incorrecta (mismo mensaje para no revelar cuál). */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> badCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos", request);
    }

    /** Cuenta inactiva. AuthService pone el mensaje: pendiente de aprobación o acceso desactivado. */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiError> disabled(DisabledException ex, HttpServletRequest request) {
        String mensaje = ex.getCause() instanceof DisabledException ? ex.getMessage() : "Tu cuenta no está activa";
        return build(HttpStatus.UNAUTHORIZED, mensaje, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> authentication(AuthenticationException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "No fue posible autenticar al usuario", request);
    }

    /** Un adoptante que intenta ver o modificar datos de otro (validado con UsuarioActual). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> accessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    /**
     * Cualquier otro error de acceso a datos. Si PostgreSQL rechazó la sentencia
     * por permisos del usuario de conexión (SQLSTATE 42501, insufficient_privilege),
     * se responde 403 con un mensaje claro en lugar de un 500 genérico.
     */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> dataAccess(DataAccessException ex, HttpServletRequest request) {
        Throwable causa = ex.getMostSpecificCause();
        if (causa instanceof SQLException sql && "42501".equals(sql.getSQLState())) {
            return build(HttpStatus.FORBIDDEN,
                    "La base de datos rechazó la operación: el usuario de conexión no tiene permiso ("
                            + sql.getMessage() + ")", request);
        }
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error al acceder a la base de datos: " + causa.getMessage(), request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String mensaje, HttpServletRequest request) {
        ApiError error = new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                mensaje, request.getRequestURI());
        return ResponseEntity.status(status).body(error);
    }
}
