package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
import com.vetopia.service.mascota.MascotaService;
import com.vetopia.service.tratamiento.TratamientoService;

/**
 * Pruebas de integración de la Fase 0. Cada prueba crea sus propios datos y
 * los elimina al terminar gracias a @Transactional (rollback automático).
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class Fase0PreparacionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private TratamientoService tratamientoService;

    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private VeterinarioRepository veterinarioRepository;

    @Autowired
    private DrogaRepository drogaRepository;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Test
    @DisplayName("Asignar un tratamiento congela el precio de venta vigente de la droga")
    void asignarTratamientoGuardaPrecioUnitario() {
        Dueno dueno = crearDueno("1000000091", "fase0.dueno@vetopia.com", "3000000091");
        Mascota mascota = crearMascota(dueno);
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga(10L, 20L);

        Tratamiento tratamiento = Tratamiento.builder()
                .fecha(LocalDate.now())
                .mascota(mascota)
                .droga(droga)
                .titulo("Tratamiento fase 0")
                .descripcion("Verificación del precio congelado")
                .build();

        tratamientoService.asignarTratamiento(tratamiento, veterinario.getId());

        assertThat(tratamiento.getPrecioUnitario()).isEqualTo(20L);

        // Un cambio posterior en el precio del medicamento no altera el valor
        // que quedó registrado en el tratamiento ya aplicado.
        droga.setPrecioVenta(99000L);
        drogaRepository.saveAndFlush(droga);

        Tratamiento guardado = tratamientoRepository.findById(tratamiento.getId()).orElseThrow();
        assertThat(guardado.getPrecioUnitario()).isEqualTo(20L);
    }

    @Test
    @DisplayName("Crear una mascota fija el ingreso y reactivarla reinicia la estadía")
    void crearYReactivarMascotaReiniciaFechaIngreso() {
        Dueno dueno = crearDueno("1000000092", "fase0.mascota@vetopia.com", "3000000092");
        LocalDate hoy = LocalDate.now();

        Mascota mascota = Mascota.builder()
                .nombre("Paciente Fase 0")
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(2.0)
                .sexo(DominioSexo.MACHO)
                .pesoKg(9.0)
                .color("Cafe")
                // El servicio debe ignorar este valor y usar la fecha de hoy.
                .fechaIngreso(hoy.minusDays(45))
                .build();

        Mascota creada = mascotaService.registrarMascota(mascota, dueno.getId(), null);

        assertThat(creada.getFechaIngreso()).isEqualTo(hoy);
        assertThat(creada.getFechaAlta()).isNull();
        assertThat(creada.getEstado()).isEqualTo(DominioEstado.ACTIVO);

        // Simula una hospitalización anterior ya cerrada.
        creada.setFechaIngreso(hoy.minusDays(10));
        creada.setFechaAlta(hoy.minusDays(2));
        mascotaRepository.saveAndFlush(creada);

        mascotaService.cambiarEstado(creada.getId(), "Activo");

        Mascota reactivada = mascotaRepository.findById(creada.getId()).orElseThrow();
        assertThat(reactivada.getFechaIngreso()).isEqualTo(hoy);
        assertThat(reactivada.getFechaAlta()).isNull();
    }

    @Test
    @DisplayName("Los errores de validación y los recursos inexistentes devuelven el JSON uniforme")
    void erroresDevuelvenCuerpoUniforme() throws Exception {
        mockMvc.perform(post("/cita")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/cita"));

        mockMvc.perform(get("/tratamiento/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/tratamiento/999999999"));
    }

    // Los métodos siguientes aíslan la creación de datos para no repetirla en
    // cada prueba. Todos los registros se revierten al finalizar la prueba.
    private Dueno crearDueno(String cedula, String correo, String celular) {
        return duenoRepository.save(Dueno.builder()
                .cedula(cedula)
                .nombre("Dueno Fase 0")
                .correo(correo)
                .contrasena("clave123")
                .celular(celular)
                .build());
    }

    private Mascota crearMascota(Dueno dueno) {
        return mascotaRepository.save(Mascota.builder()
                .nombre("Mascota Fase 0")
                .especie(DominioEspecie.GATO)
                .raza("Criollo")
                .edad(1.0)
                .sexo(DominioSexo.HEMBRA)
                .pesoKg(4.0)
                .color("Blanco")
                .fechaIngreso(LocalDate.now())
                .dueno(dueno)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private Veterinario crearVeterinario() {
        return veterinarioRepository.save(Veterinario.builder()
                .cedula("1000000093")
                .nombre("Veterinario Fase 0")
                .correo("fase0.vet@vetopia.com")
                .contrasena("vet123")
                .especialidad("Medicina General")
                .numeroAtenciones(0)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private Droga crearDroga(Long precioCompra, Long precioVenta) {
        return drogaRepository.save(Droga.builder()
                .nombre("Droga Fase 0")
                .precioCompra(precioCompra)
                .precioVenta(precioVenta)
                .unidadesDisponibles(5)
                .unidadesVendidas(0)
                .build());
    }
}
