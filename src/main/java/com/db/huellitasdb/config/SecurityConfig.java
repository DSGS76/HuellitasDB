package com.db.huellitasdb.config;

import com.db.huellitasdb.dto.ApiError;
import com.db.huellitasdb.utils.Constants;
import com.db.huellitasdb.utils.Constants.Roles;
import com.db.huellitasdb.utils.filters.JwtAuthorizationFilter;
import com.db.huellitasdb.utils.filters.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seguridad de la API REST con JWT (sin sesiones de servidor).
 *
 * Roles de la aplicación (columna usuario_sistema.rol):
 *   - Visitante (sin token): catálogo de animales disponibles, ficha, especies,
 *     vacunas, login y registro.
 *   - ADOPTANTE:   sus datos, crear / editar / cancelar sus solicitudes.
 *   - VETERINARIO: vacunas aplicadas, tratamientos y estado de salud.
 *   - COORDINADOR: administración del refugio y respuesta a las solicitudes.
 *   - REPORTES:    solo lectura del panel de reportes.
 *
 * Las reglas se evalúan en orden: gana la PRIMERA que coincide, por eso las
 * rutas específicas van antes que las generales. Todo lo que esté bajo /api y
 * no tenga una regla propia queda reservado al COORDINADOR.
 * Las restricciones por dueño del dato (un adoptante solo ve lo suyo) se
 * validan en los controladores con UsuarioActual.
 */
@Configuration
public class SecurityConfig {

    private static final String[] REPORTES_CLINICOS = {
            Constants.Reporte.BASE + Constants.Reporte.PROXIMAS_DOSIS,
            Constants.Reporte.BASE + Constants.Reporte.ANIMALES_SIN_VACUNAS,
            Constants.Reporte.BASE + Constants.Reporte.VACUNAS_SIN_APLICAR,
            Constants.Reporte.BASE + Constants.Reporte.TRATAMIENTOS_ACTIVOS,
            Constants.Reporte.BASE + Constants.Reporte.VACUNAS_POR_VETERINARIO
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtUtils jwtUtils,
                                                   UserDetailsService userDetailsService,
                                                   ObjectMapper objectMapper) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)          // API sin cookies: el token va en un encabezado
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 1. Públicos (visitante sin token)
                        .requestMatchers(HttpMethod.POST,
                                Constants.Auth.BASE + Constants.Auth.LOGIN,
                                Constants.Auth.BASE + Constants.Auth.REGISTRO,
                                Constants.Auth.BASE + Constants.Auth.REGISTRO_VETERINARIO).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                Constants.Especie.BASE + "/**",
                                Constants.Animal.BASE + Constants.Animal.DISPONIBLES,
                                Constants.Animal.BASE + Constants.Animal.FICHA,
                                Constants.Vacuna.BASE + "/**").permitAll()
                        .requestMatchers(Constants.Auth.BASE + Constants.Auth.YO).authenticated()

                        // 2. Adoptante (lo propio se verifica en el controlador)
                        .requestMatchers(HttpMethod.POST, Constants.SolicitudAdopcion.BASE).hasRole(Roles.ADOPTANTE)
                        .requestMatchers(HttpMethod.PATCH,
                                Constants.SolicitudAdopcion.BASE + Constants.SolicitudAdopcion.CANCELAR).hasRole(Roles.ADOPTANTE)
                        .requestMatchers(HttpMethod.PUT,
                                Constants.SolicitudAdopcion.BASE + Constants.SolicitudAdopcion.BY_ID).hasRole(Roles.ADOPTANTE)
                        .requestMatchers(HttpMethod.GET,
                                Constants.SolicitudAdopcion.BASE + Constants.SolicitudAdopcion.POR_ADOPTANTE,
                                Constants.SolicitudAdopcion.BASE + Constants.SolicitudAdopcion.BY_ID)
                            .hasAnyRole(Roles.ADOPTANTE, Roles.COORDINADOR)
                        // Debe ir antes de /adoptantes/{id}: si no, "por-especie-solicitada" se tomaría como un id
                        .requestMatchers(Constants.Adoptante.BASE + Constants.Adoptante.POR_ESPECIE_SOLICITADA)
                            .hasRole(Roles.COORDINADOR)
                        .requestMatchers(HttpMethod.GET, Constants.Adoptante.BASE + Constants.Adoptante.BY_ID)
                            .hasAnyRole(Roles.ADOPTANTE, Roles.COORDINADOR)
                        .requestMatchers(HttpMethod.PUT, Constants.Adoptante.BASE + Constants.Adoptante.BY_ID)
                            .hasAnyRole(Roles.ADOPTANTE, Roles.COORDINADOR)

                        // 3. Módulo clínico (veterinario registra; el coordinador solo consulta, RNF-03)
                        .requestMatchers(HttpMethod.PATCH,
                                Constants.Animal.BASE + Constants.Animal.ESTADO_SALUD).hasRole(Roles.VETERINARIO)
                        .requestMatchers(HttpMethod.GET,
                                Constants.VacunaAplicada.BASE + "/**",
                                Constants.Tratamiento.BASE + "/**",
                                Constants.Animal.BASE,
                                Constants.Animal.BASE + Constants.Animal.BY_ID)
                            .hasAnyRole(Roles.VETERINARIO, Roles.COORDINADOR)
                        .requestMatchers(Constants.VacunaAplicada.BASE + "/**").hasRole(Roles.VETERINARIO)
                        .requestMatchers(Constants.Tratamiento.BASE + "/**").hasRole(Roles.VETERINARIO)
                        .requestMatchers(HttpMethod.POST, Constants.Vacuna.BASE)
                            .hasAnyRole(Roles.VETERINARIO, Roles.COORDINADOR)
                        .requestMatchers(HttpMethod.PUT, Constants.Vacuna.BASE + Constants.Vacuna.BY_ID)
                            .hasAnyRole(Roles.VETERINARIO, Roles.COORDINADOR)

                        // 4. Reportes: los clínicos también los ve el veterinario
                        .requestMatchers(HttpMethod.GET, REPORTES_CLINICOS)
                            .hasAnyRole(Roles.COORDINADOR, Roles.VETERINARIO, Roles.REPORTES)
                        .requestMatchers(HttpMethod.GET, Constants.Reporte.BASE + "/**")
                            .hasAnyRole(Roles.COORDINADOR, Roles.REPORTES)

                        // 5. Coordinador: responder solicitudes y el resto de la administración
                        .requestMatchers(Constants.Global.API_BASE_PATH + "/**").hasRole(Roles.COORDINADOR)

                        // 6. Fuera de /api (interfaz web estática, /error): libre
                        .anyRequest().permitAll())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> escribirError(objectMapper, request,
                                response, HttpStatus.UNAUTHORIZED, "Debe iniciar sesión para usar este recurso"))
                        .accessDeniedHandler((request, response, e) -> escribirError(objectMapper, request,
                                response, HttpStatus.FORBIDDEN, "Su rol no tiene permiso para usar este recurso")))
                .addFilterBefore(new JwtAuthorizationFilter(userDetailsService, jwtUtils),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** BCrypt con costo 10: el mismo formato de los hashes del script SQL. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Lo usa AuthService para validar correo y contraseña contra usuario_sistema. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /** Permite que una interfaz servida en otro puerto de localhost consuma la API. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /** 401 y 403 con el mismo formato JSON (ApiError) que el resto de errores de la API. */
    private static void escribirError(ObjectMapper mapper, HttpServletRequest request, HttpServletResponse response,
                                      HttpStatus status, String mensaje) throws IOException {
        ApiError error = new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                mensaje, request.getRequestURI());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(), error);
    }
}
