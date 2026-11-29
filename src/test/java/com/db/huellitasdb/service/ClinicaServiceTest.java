package com.db.huellitasdb.service;

import com.db.huellitasdb.exception.BusinessRuleException;
import com.db.huellitasdb.model.Animal;
import com.db.huellitasdb.model.Vacuna;
import com.db.huellitasdb.model.VacunaAplicada;
import com.db.huellitasdb.model.Veterinario;
import com.db.huellitasdb.repository.AnimalRepository;
import com.db.huellitasdb.repository.TratamientoRepository;
import com.db.huellitasdb.repository.VacunaAplicadaRepository;
import com.db.huellitasdb.repository.VacunaRepository;
import com.db.huellitasdb.repository.VeterinarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Verifica RN-16 sin conectarse a la base de datos, usando dobles de los repositorios. */
@ExtendWith(MockitoExtension.class)
class ClinicaServiceTest {
    @Mock private AnimalRepository animalRepository;
    @Mock private VacunaRepository vacunaRepository;
    @Mock private VeterinarioRepository veterinarioRepository;
    @Mock private VacunaAplicadaRepository vacunaAplicadaRepository;
    @Mock private TratamientoRepository tratamientoRepository;
    @InjectMocks private ClinicaService service;

    @Test
    void rechazaVacunaDeOtraEspecie() {
        Animal animal = new Animal(1, "Nala", 1, "Beagle", "Hembra", null,
                LocalDate.now(), "Sano", "Disponible", null, null);
        Vacuna vacunaFelina = new Vacuna(3, "Triple felina", "Panleucopenia", 2);
        when(animalRepository.findById(1)).thenReturn(animal);
        when(vacunaRepository.findById(3)).thenReturn(vacunaFelina);
        when(veterinarioRepository.findById(1)).thenReturn(new Veterinario(1, "123", "Ana", "Ruiz",
                "TP-1", "3001234567", "ana@huellitas.co"));
        VacunaAplicada aplicacion = new VacunaAplicada(null, 1, 3, 1, LocalDate.now(), 1, null);

        assertThrows(BusinessRuleException.class, () -> service.registrarVacuna(aplicacion));
        verify(vacunaAplicadaRepository, never()).save(any());
    }
}
