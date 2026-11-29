package com.db.huellitasdb.security;

import com.db.huellitasdb.config.SecurityConfig;
import com.db.huellitasdb.controller.AnimalController;
import com.db.huellitasdb.controller.CuentaController;
import com.db.huellitasdb.controller.SolicitudAdopcionController;
import com.db.huellitasdb.dto.CrearSolicitudRequest;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.SolicitudAdopcion;
import com.db.huellitasdb.model.UsuarioSistema;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.SolicitudAdopcionRepository;
import com.db.huellitasdb.service.AdopcionService;
import com.db.huellitasdb.service.AnimalService;
import com.db.huellitasdb.service.CuentaService;
import com.db.huellitasdb.utils.filters.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la capa web con Spring Security real y repositorios simulados.
 * Comprueban que cada rol solo llegue a sus endpoints, que los errores 401/403
 * salgan en formato JSON y que la identidad se tome del token y no del JSON.
 * No necesitan PostgreSQL.
 */
@WebMvcTest(controllers = {AnimalController.class, SolicitudAdopcionController.class, CuentaController.class})
@Import({SecurityConfig.class, JwtUtils.class, UsuarioActual.class})
@TestPropertySource(properties = {
        "app.jwt.key=bGxhdmUtZGUtcHJ1ZWJhcy1zb2xvLXBhcmEtdGVzdHMtMTIzNDU2Nzg5MA==",
        "app.jwt.time=1"
})
class SeguridadRolesTest {

    @Autowired private MockMvc mvc;
    @Autowired private JwtUtils jwtUtils;

    @MockitoBean private UserDetailsService userDetailsService;
    @MockitoBean private AnimalRepository animalRepository;
    @MockitoBean private AnimalService animalService;
    @MockitoBean private SolicitudAdopcionRepository solicitudRepository;
    @MockitoBean private AdopcionService adopcionService;
    @MockitoBean private CuentaService cuentaService;

    private String tokenAdoptante;
    private String tokenVeterinario;
    private String tokenCoordinador;

    @BeforeEach
    void cuentas() {
        tokenAdoptante = token(new UsuarioSistema(10, "laura@test.co", "x", "ROLE_ADOPTANTE", true, true, 1, null));
        tokenVeterinario = token(new UsuarioSistema(11, "vet@test.co", "x", "ROLE_VETERINARIO", true, true, null, 1));
        tokenCoordinador = token(new UsuarioSistema(12, "coord@test.co", "x", "ROLE_COORDINADOR", true, true, null, null));
    }

    /** Genera un token real y hace que el filtro encuentre la cuenta al validarlo. */
    private String token(UsuarioSistema cuenta) {
        UsuarioPrincipal principal = new UsuarioPrincipal(cuenta);
        when(userDetailsService.loadUserByUsername(cuenta.getCorreo())).thenReturn(principal);
        return "Bearer " + jwtUtils.generateToken(principal);
    }

    @Test
    void visitanteVeCatalogoPublico() throws Exception {
        when(animalRepository.findDisponibles(null, null, null, null)).thenReturn(List.of());
        mvc.perform(get("/api/animales/disponibles")).andExpect(status().isOk());
    }

    @Test
    void sinTokenRecibe401EnJson() throws Exception {
        mvc.perform(get("/api/animales"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.mensaje").value("Debe iniciar sesión para usar este recurso"));
    }

    @Test
    void tokenFalsificadoEsRechazado() throws Exception {
        mvc.perform(get("/api/animales").header("Authorization", tokenCoordinador + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adoptanteNoEntraAAdministracionDeAnimales() throws Exception {
        mvc.perform(get("/api/animales").header("Authorization", tokenAdoptante))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));
    }

    @Test
    void coordinadorYVeterinarioListanAnimales() throws Exception {
        when(animalRepository.findAll()).thenReturn(List.of());
        mvc.perform(get("/api/animales").header("Authorization", tokenCoordinador)).andExpect(status().isOk());
        mvc.perform(get("/api/animales").header("Authorization", tokenVeterinario)).andExpect(status().isOk());
    }

    @Test
    void soloElVeterinarioCambiaEstadoDeSalud() throws Exception {
        when(animalService.cambiarEstadoSalud(1, "Sano")).thenReturn(new Animal());
        String body = "{\"estadoSalud\":\"Sano\"}";
        mvc.perform(patch("/api/animales/1/estado-salud").header("Authorization", tokenCoordinador)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/animales/1/estado-salud").header("Authorization", tokenVeterinario)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    @Test
    void solicitudQuedaANombreDelAdoptanteDelToken() throws Exception {
        when(adopcionService.crear(any())).thenReturn(new SolicitudAdopcion());
        // El JSON intenta crear la solicitud a nombre del adoptante 99
        mvc.perform(post("/api/solicitudes").header("Authorization", tokenAdoptante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idAdoptante\":99,\"idAnimal\":2,\"motivo\":\"Tengo espacio\"}"))
                .andExpect(status().isCreated());
        ArgumentCaptor<CrearSolicitudRequest> captor = ArgumentCaptor.forClass(CrearSolicitudRequest.class);
        verify(adopcionService).crear(captor.capture());
        assertEquals(1, captor.getValue().idAdoptante());
    }

    @Test
    void adoptanteNoVeSolicitudesAjenas() throws Exception {
        when(solicitudRepository.findById(5)).thenReturn(new SolicitudAdopcion(5, 2, 3,
                LocalDate.now(), "motivo", "Pendiente", null, null));
        mvc.perform(get("/api/solicitudes/5").header("Authorization", tokenAdoptante))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo puede consultar o modificar sus propios datos y solicitudes"));
        mvc.perform(get("/api/solicitudes/adoptante/2").header("Authorization", tokenAdoptante))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElCoordinadorRespondeSolicitudes() throws Exception {
        when(adopcionService.responder(anyInt(), any())).thenReturn(new SolicitudAdopcion());
        String body = "{\"estado\":\"Aprobada\",\"observacion\":\"ok\"}";
        mvc.perform(patch("/api/solicitudes/4/respuesta").header("Authorization", tokenAdoptante)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/solicitudes/4/respuesta").header("Authorization", tokenCoordinador)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    @Test
    void soloElCoordinadorApruebaCuentasDeVeterinario() throws Exception {
        when(cuentaService.veterinariosPendientes()).thenReturn(List.of());
        mvc.perform(get("/api/cuentas/veterinarios-pendientes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cuentas/veterinarios-pendientes").header("Authorization", tokenVeterinario))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/cuentas/3/aprobar").header("Authorization", tokenAdoptante))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/cuentas/veterinarios-pendientes").header("Authorization", tokenCoordinador))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/cuentas/3/aprobar").header("Authorization", tokenCoordinador))
                .andExpect(status().isNoContent());
        verify(cuentaService).aprobar(3);
    }
}
