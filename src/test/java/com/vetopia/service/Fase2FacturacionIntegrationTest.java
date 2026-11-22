package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.dto.facturacion.CuentaDTO;
import com.vetopia.dto.facturacion.FacturaDTO;
import com.vetopia.dto.facturacion.FacturaResumenDTO;
import com.vetopia.entities.Droga;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.Factura;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.Veterinario;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.event.MascotaDadaDeAltaEvent;
import com.vetopia.exception.AccesoDenegadoException;
import com.vetopia.exception.ReglaNegocioException;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.repository.VeterinarioRepository;
import com.vetopia.service.facturacion.ConfiguracionService;
import com.vetopia.service.facturacion.FacturacionService;
import com.vetopia.service.mascota.MascotaService;

/**
 * Pruebas de integración de la Fase 2. Cada prueba crea sus propios datos y los
 * revierte al terminar gracias al rollback de @Transactional.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
@Import(Fase2FacturacionIntegrationTest.CapturaEventosConfig.class)
class Fase2FacturacionIntegrationTest {

    private static final long TARIFA_PRUEBA = 50000L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FacturacionService facturacionService;

    @Autowired
    private ConfiguracionService configuracionService;

    @Autowired
    private MascotaService mascotaService;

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

    @Autowired
    private FacturaRepository facturaRepository;

    /** Configuración de prueba que captura el evento de alta sin enviar correos. */
    @TestConfiguration
    static class CapturaEventosConfig {
        @Bean
        CapturadorEventoAlta capturadorEventoAlta() {
            return new CapturadorEventoAlta();
        }
    }

    /** Guarda los eventos publicados para poder comprobarlos en las pruebas. */
    static class CapturadorEventoAlta {
        private static final List<MascotaDadaDeAltaEvent> eventosCompartidos = new CopyOnWriteArrayList<>();

        /** Captura el evento publicado por el alta sin necesidad de correo. */
        @EventListener
        public void capturar(MascotaDadaDeAltaEvent evento) {
            eventosCompartidos.add(evento);
        }
    }

    @Autowired
    private CapturadorEventoAlta capturadorEventoAlta;

    /** Las pruebas consultan como personal; la prueba de cliente cambia el rol. */
    @BeforeEach
    void autenticarPersonal() {
        autenticarComo("fase2.vet@vetopia.com", "VETERINARIO");
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
        CapturadorEventoAlta.eventosCompartidos.clear();
    }

    @Test
    @DisplayName("El alta el mismo día del ingreso factura un día de estadía mínimo")
    void estadíaMínimaEsUnDía() {
        configuracionService.actualizarTarifaDiaria(TARIFA_PRUEBA);
        Dueno dueno = crearDueno("9100000001", "fase2.minimo@vetopia.com", "3910000001");
        Mascota mascota = crearMascota(dueno, LocalDate.now());

        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());

        assertThat(factura.getDiasEstadia()).isEqualTo(1);
        assertThat(factura.getSubtotalEstadia()).isEqualTo(TARIFA_PRUEBA);
        assertThat(factura.getTotal()).isEqualTo(TARIFA_PRUEBA);
    }

    @Test
    @DisplayName("Tres días y cuatro tratamientos generan el total esperado")
    void totalConTresDíasYCuatroTratamientos() {
        configuracionService.actualizarTarifaDiaria(TARIFA_PRUEBA);
        Dueno dueno = crearDueno("9100000002", "fase2.total@vetopia.com", "3910000002");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(3));
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga();
        long[] precios = { 100L, 200L, 300L, 400L };
        for (long precio : precios) {
            tratamientoRepository.save(crearTratamiento(mascota, veterinario, droga, precio));
        }

        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());
        long esperadoTratamientos = 100L + 200L + 300L + 400L;
        long esperadoEstadia = 3L * TARIFA_PRUEBA;

        assertThat(factura.getDiasEstadia()).isEqualTo(3);
        assertThat(factura.getSubtotalEstadia()).isEqualTo(esperadoEstadia);
        assertThat(factura.getSubtotalTratamientos()).isEqualTo(esperadoTratamientos);
        assertThat(factura.getTotal()).isEqualTo(esperadoEstadia + esperadoTratamientos);
        assertThat(facturacionService.obtenerFactura(factura.getId()).getTratamientos()).hasSize(4);
    }

    @Test
    @DisplayName("No se puede dar de alta una mascota inactiva")
    void altaDeMascotaInactivaFalla() {
        Dueno dueno = crearDueno("9100000003", "fase2.inactiva@vetopia.com", "3910000003");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(2));
        mascota.setEstado(DominioEstado.INACTIVO);
        mascotaRepository.save(mascota);

        assertThatThrownBy(() -> facturacionService.darDeAltaYFacturar(mascota.getId()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("activa");
        assertThat(facturaRepository.findByMascotaIdOrderByFechaEmisionDesc(mascota.getId())).isEmpty();
    }

    @Test
    @DisplayName("El alta cierra la estadía, asocia tratamientos y publica el evento")
    void altaCierraEstadíaYPublicaEvento() {
        Dueno dueno = crearDueno("9100000004", "fase2.evento@vetopia.com", "3910000004");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(2));
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga();
        Tratamiento tratamiento = tratamientoRepository.save(
                crearTratamiento(mascota, veterinario, droga, 250L));

        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());
        Mascota trasAlta = mascotaRepository.findById(mascota.getId()).orElseThrow();

        assertThat(trasAlta.getEstado()).isEqualTo(DominioEstado.INACTIVO);
        assertThat(trasAlta.getFechaAlta()).isEqualTo(LocalDate.now());
        assertThat(tratamientoRepository.findById(tratamiento.getId()).orElseThrow().getFactura().getId())
                .isEqualTo(factura.getId());
        assertThat(CapturadorEventoAlta.eventosCompartidos)
                .anySatisfy(evento -> {
                    assertThat(evento.mascotaId()).isEqualTo(mascota.getId());
                    assertThat(evento.facturaId()).isEqualTo(factura.getId());
                });
    }

    @Test
    @DisplayName("Cambiar tarifa o precios después del alta no altera la factura")
    void facturaNoCambiaTrasModificarTarifaOPrecio() {
        configuracionService.actualizarTarifaDiaria(TARIFA_PRUEBA);
        Dueno dueno = crearDueno("9100000005", "fase2.congelada@vetopia.com", "3910000005");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(2));
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga();
        tratamientoRepository.save(crearTratamiento(mascota, veterinario, droga, 150L));

        Factura emitida = facturacionService.darDeAltaYFacturar(mascota.getId());
        long totalOriginal = emitida.getTotal();

        configuracionService.actualizarTarifaDiaria(999999L);
        droga.setPrecioVenta(999999L);
        drogaRepository.save(droga);

        FacturaDTO consultada = facturacionService.obtenerFactura(emitida.getId());
        assertThat(consultada.getTotal()).isEqualTo(totalOriginal);
        assertThat(consultada.getTarifaDiaria()).isEqualTo(TARIFA_PRUEBA);
        assertThat(consultada.getTratamientos().get(0).getPrecioUnitario()).isEqualTo(150L);
    }

    @Test
    @DisplayName("Una segunda hospitalización genera otra factura sin tratamientos ya facturados")
    void segundaHospitalizaciónFacturaDistinta() {
        Dueno dueno = crearDueno("9100000006", "fase2.reingreso@vetopia.com", "3910000006");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(4));
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga();
        tratamientoRepository.save(crearTratamiento(mascota, veterinario, droga, 300L));

        Factura primera = facturacionService.darDeAltaYFacturar(mascota.getId());
        assertThat(facturacionService.obtenerFactura(primera.getId()).getTratamientos()).hasSize(1);

        mascotaService.cambiarEstado(mascota.getId(), "Activo");
        Mascota reactivada = mascotaRepository.findById(mascota.getId()).orElseThrow();
        assertThat(reactivada.getFechaIngreso()).isEqualTo(LocalDate.now());
        assertThat(reactivada.getFechaAlta()).isNull();

        tratamientoRepository.save(crearTratamiento(mascota, veterinario, droga, 700L));
        Factura segunda = facturacionService.darDeAltaYFacturar(mascota.getId());

        assertThat(segunda.getId()).isNotEqualTo(primera.getId());
        FacturaDTO detalleSegunda = facturacionService.obtenerFactura(segunda.getId());
        assertThat(detalleSegunda.getTratamientos()).hasSize(1);
        assertThat(detalleSegunda.getTratamientos().get(0).getPrecioUnitario()).isEqualTo(700L);
        assertThat(detalleSegunda.getSubtotalTratamientos()).isEqualTo(700L);
    }

    @Test
    @DisplayName("El endpoint de PDF devuelve application/pdf y un cuerpo no vacío")
    void descargaPdf() throws Exception {
        Dueno dueno = crearDueno("9100000007", "fase2.pdf@vetopia.com", "3910000007");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(2));
        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());

        mockMvc.perform(get("/api/facturas/{id}/pdf", factura.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"factura-" + factura.getId() + ".pdf\""))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());
    }

    @Test
    @DisplayName("La cuenta parcial calcula sin persistir facturas ni cerrar la estadía")
    void cuentaParcialNoPersiste() {
        configuracionService.actualizarTarifaDiaria(TARIFA_PRUEBA);
        Dueno dueno = crearDueno("9100000008", "fase2.cuenta@vetopia.com", "3910000008");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(2));
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga();
        Tratamiento tratamiento = tratamientoRepository.save(
                crearTratamiento(mascota, veterinario, droga, 125L));
        long facturasAntes = facturaRepository.count();

        CuentaDTO cuenta = facturacionService.calcularCuentaParcial(mascota.getId());

        assertThat(cuenta.getDiasEstadia()).isEqualTo(2);
        assertThat(cuenta.getTotal()).isEqualTo(2L * TARIFA_PRUEBA + 125L);
        assertThat(cuenta.getTratamientos()).hasSize(1);
        assertThat(facturaRepository.count()).isEqualTo(facturasAntes);
        assertThat(mascotaRepository.findById(mascota.getId()).orElseThrow().getEstado())
                .isEqualTo(DominioEstado.ACTIVO);
        assertThat(tratamientoRepository.findById(tratamiento.getId()).orElseThrow().getFactura()).isNull();
    }

    @Test
    @DisplayName("Los listados y la tarifa responden por los endpoints administrativos")
    void endpointsDeConsulta() throws Exception {
        configuracionService.actualizarTarifaDiaria(TARIFA_PRUEBA);
        Dueno dueno = crearDueno("9100000009", "fase2.endpoints@vetopia.com", "3910000009");
        Mascota mascota = crearMascota(dueno, LocalDate.now().minusDays(1));

        mockMvc.perform(get("/api/admin/configuracion/tarifa"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"tarifaDiaria\":" + TARIFA_PRUEBA + "}"));

        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());
        List<FacturaResumenDTO> facturas = facturacionService.listarFacturasDeMascota(mascota.getId());
        assertThat(facturas).extracting(FacturaResumenDTO::getId).contains(factura.getId());

        mockMvc.perform(get("/api/mascotas/{id}/facturas", mascota.getId()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/facturas/{id}", factura.getId()))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Un cliente solo ve facturas de sus propias mascotas")
    void clienteSoloVeSusFacturas() {
        Dueno dueno = crearDueno("9100000010", "fase2.cliente@vetopia.com", "3910000010");
        Dueno otroDueno = crearDueno("9100000011", "fase2.otro@vetopia.com", "3910000011");
        Mascota propia = crearMascota(dueno, LocalDate.now().minusDays(1));
        Mascota ajena = crearMascota(otroDueno, LocalDate.now().minusDays(1));
        facturacionService.darDeAltaYFacturar(propia.getId());
        facturacionService.darDeAltaYFacturar(ajena.getId());

        autenticarComo("fase2.cliente@vetopia.com", "DUENO");

        assertThat(facturacionService.listarFacturasDeMascota(propia.getId())).isNotEmpty();
        assertThatThrownBy(() -> facturacionService.listarFacturasDeMascota(ajena.getId()))
                .isInstanceOf(AccesoDenegadoException.class);
    }

    /** Simula el usuario autenticado que llega desde el filtro JWT. */
    private void autenticarComo(String correo, String rol) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(correo, "clave",
                        List.of(new SimpleGrantedAuthority(rol))));
    }

    private Droga crearDroga() {
        return drogaRepository.save(Droga.builder()
                .nombre("Droga Fase 2")
                .precioCompra(50L)
                .precioVenta(200L)
                .unidadesDisponibles(50)
                .unidadesVendidas(0)
                .umbralMinimo(5)
                .build());
    }

    private Dueno crearDueno(String cedula, String correo, String celular) {
        return duenoRepository.save(Dueno.builder()
                .cedula(cedula)
                .nombre("Dueno Fase 2")
                .correo(correo)
                .contrasena("clave123")
                .celular(celular)
                .build());
    }

    private Mascota crearMascota(Dueno dueno, LocalDate fechaIngreso) {
        return mascotaRepository.save(Mascota.builder()
                .nombre("Mascota Fase 2")
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(3.0)
                .sexo(DominioSexo.HEMBRA)
                .pesoKg(9.0)
                .color("Cafe")
                .fechaIngreso(fechaIngreso)
                .dueno(dueno)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private Veterinario crearVeterinario() {
        return veterinarioRepository.save(Veterinario.builder()
                .cedula("9190000099")
                .nombre("Veterinario Fase 2")
                .correo("fase2.vet@vetopia.com")
                .contrasena("vet123")
                .especialidad("Medicina General")
                .numeroAtenciones(0)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private Tratamiento crearTratamiento(Mascota mascota, Veterinario veterinario, Droga droga, long precio) {
        return Tratamiento.builder()
                .fecha(LocalDate.now().minusDays(1))
                .mascota(mascota)
                .veterinario(veterinario)
                .droga(droga)
                .titulo("Tratamiento Fase 2")
                .descripcion("Prueba de facturación")
                .completado(true)
                .precioUnitario(precio)
                .build();
    }
}
