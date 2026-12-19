package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.vetopia.entities.Cita;
import com.vetopia.entities.Droga;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.EstadoCita;
import com.vetopia.entities.Factura;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.Veterinario;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.repository.CitaRepository;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.repository.VeterinarioRepository;
import com.vetopia.service.dueno.DuenoService;

import java.time.LocalDateTime;

/** Regresión AC19: el borrado de un dueño elimina mascotas, tratamientos y facturas. */
@SpringBootTest
@ActiveProfiles("test")
class CascadaEliminacionIntegrationTest {

    @Autowired
    private DuenoService duenoService;

    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private DrogaRepository drogaRepository;

    @Autowired
    private VeterinarioRepository veterinarioRepository;

    @Autowired
    private CitaRepository citaRepository;

    private Long duenoId;
    private Long mascotaId;
    private Long tratamientoId;
    private Long facturaId;
    private Long drogaId;
    private Long veterinarioId;
    private Long citaId;

    @AfterEach
    void limpiarDatos() {
        citaRepository.deleteAllById(listaSegura(citaId));
        facturaRepository.deleteAllById( listaSegura(facturaId));
        tratamientoRepository.deleteAllById(listaSegura(tratamientoId));
        mascotaRepository.deleteAllById(listaSegura(mascotaId));
        duenoRepository.deleteAllById(listaSegura(duenoId));
        drogaRepository.deleteAllById(listaSegura(drogaId));
        veterinarioRepository.deleteAllById(listaSegura(veterinarioId));
    }

    @Test
    @DisplayName("Eliminar un dueño borra mascotas con tratamientos y facturas sin violar FK")
    void eliminarDuenoConFacturaEliminaTodo() {
        Dueno dueno = duenoRepository.save(Dueno.builder()
                .cedula("9199999901")
                .nombre("Dueño AC19")
                .correo("ac19@vetopia.com")
                .contrasena("clave123")
                .celular("3919999901")
                .build());
        duenoId = dueno.getId();

        Mascota mascota = mascotaRepository.save(Mascota.builder()
                .nombre("Mascota AC19")
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(4.0)
                .sexo(DominioSexo.MACHO)
                .pesoKg(10.0)
                .color("Cafe")
                .fechaIngreso(LocalDate.now().minusDays(2))
                .dueno(dueno)
                .estado(DominioEstado.ACTIVO)
                .build());
        mascotaId = mascota.getId();

        Droga droga = drogaRepository.save(Droga.builder()
                .nombre("Droga AC19")
                .precioCompra(100L)
                .precioVenta(200L)
                .unidadesDisponibles(10)
                .unidadesVendidas(0)
                .build());
        drogaId = droga.getId();
        Veterinario veterinario = veterinarioRepository.save(Veterinario.builder()
                .cedula("9199999902")
                .nombre("Veterinario AC19")
                .correo("ac19.vet@vetopia.com")
                .contrasena("clave123")
                .especialidad("Medicina General")
                .numeroAtenciones(0)
                .estado(DominioEstado.ACTIVO)
                .build());
        veterinarioId = veterinario.getId();

        Factura factura = facturaRepository.save(Factura.builder()
                .mascota(mascota)
                .fechaEmision(LocalDate.now())
                .diasEstadia(2)
                .tarifaDiaria(50000L)
                .subtotalEstadia(100000L)
                .subtotalTratamientos(200L)
                .total(100200L)
                .build());
        facturaId = factura.getId();

        Tratamiento tratamiento = tratamientoRepository.save(Tratamiento.builder()
                .fecha(LocalDate.now().minusDays(1))
                .mascota(mascota)
                .veterinario(veterinario)
                .droga(droga)
                .titulo("Tratamiento AC19")
                .descripcion("Prueba de cascada")
                .completado(true)
                .precioUnitario(200L)
                .factura(factura)
                .build());
        tratamientoId = tratamiento.getId();

        duenoService.eliminarCliente(duenoId);

        assertThat(duenoRepository.findById(duenoId)).isEmpty();
        assertThat(mascotaRepository.findById(mascotaId)).isEmpty();
        assertThat(tratamientoRepository.findById(tratamientoId)).isEmpty();
        assertThat(facturaRepository.findById(facturaId)).isEmpty();
    }

    @Test
    @DisplayName("Eliminar un dueño con citas agendadas también borra sus citas sin violar FK")
    void eliminarDuenoConCitasEliminaLasCitas() {
        Dueno dueno = duenoRepository.save(Dueno.builder()
                .cedula("9199999903")
                .nombre("Dueño AC19 con citas")
                .correo("ac19.citas@vetopia.com")
                .contrasena("clave123")
                .celular("3919999903")
                .build());
        duenoId = dueno.getId();

        Veterinario veterinario = veterinarioRepository.save(Veterinario.builder()
                .cedula("9199999904")
                .nombre("Veterinario AC19 Citas")
                .correo("ac19.vet.citas@vetopia.com")
                .contrasena("clave123")
                .especialidad("Medicina General")
                .numeroAtenciones(0)
                .estado(DominioEstado.ACTIVO)
                .build());
        veterinarioId = veterinario.getId();

        LocalDateTime inicio = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Cita cita = citaRepository.save(Cita.builder()
                .dueno(dueno)
                .veterinario(veterinario)
                .fechaHoraInicio(inicio)
                .fechaHoraFin(inicio.plusMinutes(30))
                .motivo("Consulta de cascada AC19")
                .especialidad("Medicina General")
                .estado(EstadoCita.CONFIRMADA)
                .creadaEn(LocalDateTime.now())
                .build());
        citaId = cita.getId();

        // Antes del arreglo esto reventaba con violación de FK sobre citas.dueno_id.
        duenoService.eliminarCliente(duenoId);

        assertThat(duenoRepository.findById(duenoId)).isEmpty();
        assertThat(citaRepository.findById(citaId)).isEmpty();
    }

    /** Devuelve una lista vacía en lugar de una lista con un identificador nulo. */
    private java.util.List<Long> listaSegura(Long id) {
        return id == null ? java.util.List.of() : java.util.List.of(id);
    }
}
