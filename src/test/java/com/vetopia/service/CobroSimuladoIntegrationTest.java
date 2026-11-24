package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.dto.cobro.ComprobantePagoDTO;
import com.vetopia.dto.cobro.CuentaCobroDTO;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.EstadoCobro;
import com.vetopia.entities.Factura;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.exception.AccesoDenegadoException;
import com.vetopia.exception.ReglaNegocioException;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.service.CobrosReporteBuilder;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.service.cobro.CobroService;
import com.vetopia.service.facturacion.ConfiguracionService;
import com.vetopia.service.facturacion.FacturacionService;

/** Pruebas de integración del cobro simulado y sus reglas de acceso. */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class CobroSimuladoIntegrationTest {

    private static final long TARIFA_PRUEBA = 60000L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CobroService cobroService;

    @Autowired
    private FacturacionService facturacionService;

    @Autowired
    private ConfiguracionService configuracionService;

    @Autowired
    private CobrosReporteBuilder cobrosReporteBuilder;

    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @BeforeEach
    void autenticarVeterinario() {
        autenticarComo("cobro.vet@vetopia.com", "VETERINARIO");
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("El cliente ve solo sus cuentas, paga una vez y descarga el comprobante")
    void clienteVeSusCuentasYPagaUnaVez() throws Exception {
        configuracionService.actualizarTarifaDiaria(TARIFA_PRUEBA);
        Dueno dueno = crearDueno("9200000001", "cobro.cliente@vetopia.com");
        Dueno otroDueno = crearDueno("9200000002", "cobro.otro@vetopia.com");
        Mascota propia = crearMascota(dueno);
        Mascota ajena = crearMascota(otroDueno);
        Factura facturaPropia = facturacionService.darDeAltaYFacturar(propia.getId());
        Factura facturaAjena = facturacionService.darDeAltaYFacturar(ajena.getId());

        autenticarComo(dueno.getCorreo(), "DUENO");

        List<CuentaCobroDTO> cuentas = cobroService.listarDelCliente(dueno.getCorreo());
        assertThat(cuentas).extracting(CuentaCobroDTO::facturaId)
                .contains(facturaPropia.getId())
                .doesNotContain(facturaAjena.getId());
        assertThatThrownBy(() -> cobroService.obtenerDelCliente(facturaAjena.getId(), dueno.getCorreo()))
                .isInstanceOf(AccesoDenegadoException.class);

        CuentaCobroDTO cuenta = cobroService.obtenerDelCliente(facturaPropia.getId(), dueno.getCorreo());
        assertThat(cuenta.puedePagar()).isTrue();

        ComprobantePagoDTO comprobante = cobroService.pagarSimulado(facturaPropia.getId(), dueno.getCorreo());
        assertThat(comprobante.referenciaPago()).startsWith("SIM-" + facturaPropia.getId() + "-");
        assertThat(comprobante.total()).isEqualTo(facturaPropia.getTotal());

        Factura pagada = facturaRepository.findById(facturaPropia.getId()).orElseThrow();
        assertThat(pagada.getEstadoCobro()).isEqualTo(EstadoCobro.PAGADA);
        assertThat(pagada.getReferenciaPago()).isEqualTo(comprobante.referenciaPago());
        assertThat(pagada.getFechaPago()).isNotNull();
        assertThat(pagada.getValorPagado()).isEqualTo(pagada.getTotal());

        ComprobantePagoDTO repetido = cobroService.pagarSimulado(facturaPropia.getId(), dueno.getCorreo());
        assertThat(repetido.referenciaPago()).isEqualTo(comprobante.referenciaPago());
        // H2 guarda microsegundos; el DTO en memoria conserva nanosegundos.
        assertThat(repetido.fechaPago().truncatedTo(ChronoUnit.MILLIS))
                .isEqualTo(comprobante.fechaPago().truncatedTo(ChronoUnit.MILLIS));

        mockMvc.perform(get("/api/cliente/cuentas/{id}/comprobante", facturaPropia.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());
    }

    @Test
    @DisplayName("El reenvío registra intentos sin alterar una factura ya pagada")
    void reenvioRegistraIntentos() {
        Dueno dueno = crearDueno("9200000003", "cobro.reenvio@vetopia.com");
        Mascota mascota = crearMascota(dueno);
        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());

        cobroService.registrarEnvio(factura.getId());
        cobroService.registrarEnvio(factura.getId());

        Factura enviada = facturaRepository.findById(factura.getId()).orElseThrow();
        assertThat(enviada.getEstadoCobro()).isEqualTo(EstadoCobro.ENVIADA);
        assertThat(enviada.getIntentosEnvio()).isEqualTo(2);
        assertThat(enviada.getFechaEnvioCuenta()).isNotNull();

        cobroService.pagarSimulado(factura.getId(), dueno.getCorreo());
        cobroService.registrarEnvio(factura.getId());

        assertThat(facturaRepository.findById(factura.getId()).orElseThrow().getEstadoCobro())
                .isEqualTo(EstadoCobro.PAGADA);
    }

    @Test
    @DisplayName("Una factura sin cargo no ofrece pago simulado")
    void facturaSinCargoNoEsPagable() {
        Dueno dueno = crearDueno("9200000004", "cobro.cero@vetopia.com");
        Mascota mascota = crearMascota(dueno);
        Factura factura = facturaRepository.save(Factura.builder()
                .mascota(mascota)
                .fechaEmision(LocalDate.now())
                .diasEstadia(1)
                .tarifaDiaria(0L)
                .subtotalEstadia(0L)
                .subtotalTratamientos(0L)
                .total(0L)
                .build());
        autenticarComo(dueno.getCorreo(), "DUENO");

        assertThat(cobroService.obtenerDelCliente(factura.getId(), dueno.getCorreo()).puedePagar()).isFalse();
        assertThatThrownBy(() -> cobroService.pagarSimulado(factura.getId(), dueno.getCorreo()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("cargo");
    }

    @Test
    @DisplayName("El reporte de cobros respeta el mes y muestra los tres estados")
    void reporteDeCobrosIncluyeLosTresEstados() {
        crearFacturaEnEstado("9200000005", "cobro.pendiente@vetopia.com", EstadoCobro.PENDIENTE);
        crearFacturaEnEstado("9200000006", "cobro.enviada@vetopia.com", EstadoCobro.ENVIADA);
        crearFacturaEnEstado("9200000007", "cobro.pagada@vetopia.com", EstadoCobro.PAGADA);

        ReporteTabular reporte = cobrosReporteBuilder.construir(
                LocalDate.now().getMonthValue(), LocalDate.now().getYear());

        assertThat(reporte.secciones()).hasSize(1);
        assertThat(reporte.secciones().get(0).filas()).hasSizeGreaterThanOrEqualTo(3);
        assertThat(reporte.secciones().get(0).filas().toString())
                .contains("PENDIENTE", "ENVIADA", "PAGADA");
    }

    private void crearFacturaEnEstado(String cedula, String correo, EstadoCobro estado) {
        Dueno dueno = crearDueno(cedula, correo);
        Mascota mascota = crearMascota(dueno);
        facturaRepository.save(Factura.builder()
                .mascota(mascota)
                .fechaEmision(LocalDate.now())
                .diasEstadia(1)
                .tarifaDiaria(TARIFA_PRUEBA)
                .subtotalEstadia(TARIFA_PRUEBA)
                .subtotalTratamientos(0L)
                .total(TARIFA_PRUEBA)
                .estadoCobro(estado)
                .build());
    }

    private void autenticarComo(String correo, String rol) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(correo, "clave",
                        List.of(new SimpleGrantedAuthority(rol))));
    }

    private Dueno crearDueno(String cedula, String correo) {
        return duenoRepository.save(Dueno.builder()
                .cedula(cedula)
                .nombre("Dueño Cobro")
                .correo(correo)
                .contrasena("clave123")
                .celular(cedula)
                .build());
    }

    private Mascota crearMascota(Dueno dueno) {
        return mascotaRepository.save(Mascota.builder()
                .nombre("Mascota Cobro")
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(2.0)
                .sexo(DominioSexo.MACHO)
                .pesoKg(8.0)
                .color("Cafe")
                .fechaIngreso(LocalDate.now().minusDays(1))
                .dueno(dueno)
                .estado(DominioEstado.ACTIVO)
                .build());
    }
}
