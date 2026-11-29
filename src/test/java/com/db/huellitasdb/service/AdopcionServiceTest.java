package com.db.huellitasdb.service;

import com.db.huellitasdb.dto.CancelarSolicitudRequest;
import com.db.huellitasdb.dto.CrearSolicitudRequest;
import com.db.huellitasdb.dto.ResponderSolicitudRequest;
import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.model.Adoptante;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.SolicitudAdopcion;
import com.db.huellitasdb.repository.AdoptanteRepository;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.SolicitudAdopcionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de las reglas de adopción con repositorios simulados.
 * No necesitan PostgreSQL: Mockito permite comprobar qué operaciones ejecuta
 * el servicio y que los casos inválidos nunca lleguen a guardar cambios.
 */
@ExtendWith(MockitoExtension.class)
class AdopcionServiceTest {
    @Mock
    private SolicitudAdopcionRepository solicitudRepository;
    @Mock
    private AnimalRepository animalRepository;
    @Mock
    private AdoptanteRepository adoptanteRepository;
    @InjectMocks
    private AdopcionService service;

    @Test
    void crearSolicitudDejaAnimalEnProceso() {
        when(adoptanteRepository.findById(1)).thenReturn(adoptante());
        when(animalRepository.findByIdForUpdate(8)).thenReturn(animal(8, "Disponible"));
        when(solicitudRepository.save(any(SolicitudAdopcion.class))).thenReturn(20);
        SolicitudAdopcion creada = new SolicitudAdopcion(20, 1, 8, LocalDate.now(),
                "Quiero darle un hogar", "Pendiente", null, null);
        when(solicitudRepository.findById(20)).thenReturn(creada);

        SolicitudAdopcion resultado = service.crear(new CrearSolicitudRequest(1, 8, "Quiero darle un hogar"));

        assertEquals("Pendiente", resultado.getEstado());
        verify(animalRepository).updateEstadoAdopcion(8, "En proceso");
    }

    @Test
    void noCreaSolicitudParaAnimalNoDisponible() {
        when(adoptanteRepository.findById(1)).thenReturn(adoptante());
        when(animalRepository.findByIdForUpdate(8)).thenReturn(animal(8, "Adoptado"));

        assertThrows(BusinessRuleException.class,
                () -> service.crear(new CrearSolicitudRequest(1, 8, "Motivo válido")));
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void aprobarSolicitudMarcaAnimalComoAdoptado() {
        SolicitudAdopcion pendiente = new SolicitudAdopcion(20, 1, 8, LocalDate.now().minusDays(2),
                "Motivo", "Pendiente", null, null);
        when(solicitudRepository.findByIdForUpdate(20)).thenReturn(pendiente);
        when(animalRepository.findByIdForUpdate(8)).thenReturn(animal(8, "En proceso"));
        when(solicitudRepository.findById(20)).thenReturn(new SolicitudAdopcion(20, 1, 8,
                pendiente.getFechaSolicitud(), "Motivo", "Aprobada", LocalDate.now(), "Aprobada por entrevista"));

        SolicitudAdopcion resultado = service.responder(20,
                new ResponderSolicitudRequest("Aprobada", "Aprobada por entrevista"));

        assertEquals("Aprobada", resultado.getEstado());
        verify(animalRepository).updateEstadoAdopcion(8, "Adoptado");
        verify(solicitudRepository).rechazarPendientesDelAnimal(8, 20,
                "El animal fue asignado a otra solicitud aprobada");
    }

    @Test
    void otroAdoptanteNoPuedeCancelarLaSolicitud() {
        SolicitudAdopcion pendiente = new SolicitudAdopcion(20, 1, 8, LocalDate.now(),
                "Motivo", "Pendiente", null, null);
        when(solicitudRepository.findByIdForUpdate(20)).thenReturn(pendiente);

        assertThrows(BusinessRuleException.class,
                () -> service.cancelar(20, new CancelarSolicitudRequest(2, "Cancelar")));
        verify(solicitudRepository, never()).responder(any(Integer.class), any(), any());
    }

    private Adoptante adoptante() {
        return new Adoptante(1, "123", "Laura", "Pérez", LocalDate.now().minusYears(25),
                "3001234567", "laura@correo.com", "Calle 1", "Bogotá", "Casa");
    }

    private Animal animal(int id, String estado) {
        return new Animal(id, "Nala", 1, "Beagle", "Hembra", LocalDate.now().minusYears(2),
                LocalDate.now().minusMonths(2), "Sano", estado, "Sociable", "https://foto.jpg");
    }
}
