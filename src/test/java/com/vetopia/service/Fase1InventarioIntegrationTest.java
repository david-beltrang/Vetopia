package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.dto.AlertaInventarioDTO;
import com.vetopia.entities.Droga;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.Veterinario;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.repository.VeterinarioRepository;
import com.vetopia.service.inventario.InventarioService;
import com.vetopia.service.tratamiento.TratamientoService;

/**
 * Pruebas de integración de la Fase 1. Cada prueba crea sus propios datos y
 * los elimina al terminar gracias al rollback automático de @Transactional.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class Fase1InventarioIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private TratamientoService tratamientoService;

    @Autowired
    private DrogaRepository drogaRepository;

    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private VeterinarioRepository veterinarioRepository;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Test
    @DisplayName("Solo aparecen en alertas los medicamentos en o bajo su umbral")
    void soloMedicamentosBajoUmbralAparecen() {
        Droga baja = crearDroga("Droga baja fase 1", 3, 10);
        Droga alta = crearDroga("Droga alta fase 1", 20, 10);

        List<Long> idsAlertados = inventarioService.obtenerAlertas().stream()
                .map(AlertaInventarioDTO::getMedicamentoId)
                .toList();

        assertThat(idsAlertados).contains(baja.getId()).doesNotContain(alta.getId());
    }

    @Test
    @DisplayName("Aplicar tratamientos hasta bajar del umbral crea la alerta")
    void aplicarTratamientosGeneraAlerta() {
        Droga droga = crearDroga("Droga consumo fase 1", 12, 10);
        Dueno dueno = crearDueno("9000000091", "fase1.consumo@vetopia.com", "3900000091");
        Mascota mascota = crearMascota(dueno);
        Veterinario veterinario = crearVeterinario();

        assertThat(buscarAlerta(droga.getId())).isNull();

        for (int i = 0; i < 3; i++) {
            tratamientoService.asignarTratamiento(crearTratamiento(mascota, veterinario, droga), veterinario.getId());
        }

        AlertaInventarioDTO alerta = buscarAlerta(droga.getId());
        assertThat(alerta).isNotNull();
        assertThat(alerta.getConsumoUltimos30Dias()).isEqualTo(3L);
        assertThat(alerta.getUnidadesDisponibles()).isEqualTo(9);
        assertThat(alerta.getCantidadSugeridaReabastecer()).isEqualTo(1L);
    }

    @Test
    @DisplayName("La sugerencia usa el consumo alto o repone hasta el umbral cuando el consumo es cero")
    void sugerenciaDeReabastecimientoEsCorrecta() {
        Droga altoConsumo = crearDroga("Droga alto consumo fase 1", 2, 5);
        Droga sinConsumo = crearDroga("Droga sin consumo fase 1", 1, 8);
        Dueno dueno = crearDueno("9000000092", "fase1.sugerencia@vetopia.com", "3900000092");
        Mascota mascota = crearMascota(dueno);
        Veterinario veterinario = crearVeterinario();

        for (int i = 0; i < 10; i++) {
            tratamientoRepository.save(crearTratamiento(mascota, veterinario, altoConsumo));
        }

        AlertaInventarioDTO alertaAltoConsumo = buscarAlerta(altoConsumo.getId());
        assertThat(alertaAltoConsumo.getConsumoUltimos30Dias()).isEqualTo(10L);
        assertThat(alertaAltoConsumo.getCantidadSugeridaReabastecer()).isEqualTo(8L);

        AlertaInventarioDTO alertaSinConsumo = buscarAlerta(sinConsumo.getId());
        assertThat(alertaSinConsumo.getConsumoUltimos30Dias()).isZero();
        assertThat(alertaSinConsumo.getCantidadSugeridaReabastecer()).isEqualTo(7L);
    }

    @Test
    @DisplayName("Actualizar el umbral valida el valor y el identificador de la droga")
    void actualizarUmbralValidaEntradaYRecurso() throws Exception {
        Droga droga = crearDroga("Droga umbral fase 1", 4, 6);

        mockMvc.perform(put("/api/admin/medicamentos/{id}/umbral", droga.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"umbralMinimo\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/admin/medicamentos/999999999/umbral")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"umbralMinimo\": 15}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(put("/api/admin/medicamentos/{id}/umbral", droga.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"umbralMinimo\": 0}"))
                .andExpect(status().isNoContent());

        assertThat(drogaRepository.findById(droga.getId()).orElseThrow().getUmbralMinimo()).isZero();
    }

    /** Busca la alerta de una droga dentro de las alertas calculadas. */
    private AlertaInventarioDTO buscarAlerta(Long drogaId) {
        return inventarioService.obtenerAlertas().stream()
                .filter(alerta -> alerta.getMedicamentoId().equals(drogaId))
                .findFirst()
                .orElse(null);
    }

    private Droga crearDroga(String nombre, int unidadesDisponibles, int umbralMinimo) {
        return drogaRepository.save(Droga.builder()
                .nombre(nombre)
                .precioCompra(100L)
                .precioVenta(200L)
                .unidadesDisponibles(unidadesDisponibles)
                .unidadesVendidas(0)
                .umbralMinimo(umbralMinimo)
                .build());
    }

    private Dueno crearDueno(String cedula, String correo, String celular) {
        return duenoRepository.save(Dueno.builder()
                .cedula(cedula)
                .nombre("Dueno Fase 1")
                .correo(correo)
                .contrasena("clave123")
                .celular(celular)
                .build());
    }

    private Mascota crearMascota(Dueno dueno) {
        return mascotaRepository.save(Mascota.builder()
                .nombre("Mascota Fase 1")
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(2.0)
                .sexo(DominioSexo.MACHO)
                .pesoKg(8.0)
                .color("Cafe")
                .fechaIngreso(LocalDate.now())
                .dueno(dueno)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private Veterinario crearVeterinario() {
        return veterinarioRepository.save(Veterinario.builder()
                .cedula("9000000093")
                .nombre("Veterinario Fase 1")
                .correo("fase1.vet@vetopia.com")
                .contrasena("vet123")
                .especialidad("Medicina General")
                .numeroAtenciones(0)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private Tratamiento crearTratamiento(Mascota mascota, Veterinario veterinario, Droga droga) {
        return Tratamiento.builder()
                .fecha(LocalDate.now().minusDays(1))
                .mascota(mascota)
                .veterinario(veterinario)
                .droga(droga)
                .titulo("Tratamiento Fase 1")
                .descripcion("Prueba de alertas de inventario")
                .completado(true)
                .precioUnitario(200L)
                .build();
    }
}
