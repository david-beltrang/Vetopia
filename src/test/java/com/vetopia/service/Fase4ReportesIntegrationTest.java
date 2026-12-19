package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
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

import com.vetopia.entities.Droga;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.Veterinario;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.service.VentasReporteBuilder;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.repository.VeterinarioRepository;
import com.vetopia.service.dueno.DuenoService;
import com.vetopia.service.estadisticas.EstadisticasVentasService;
import com.vetopia.service.facturacion.ConfiguracionService;
import com.vetopia.service.facturacion.FacturacionService;

/** Pruebas de integración de los tres reportes (T4.6 a T4.14). */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class Fase4ReportesIntegrationTest {

    private static final YearMonth MES_PRUEBA = YearMonth.of(2021, 6);
    private static final YearMonth MES_VACIO = YearMonth.of(2020, 1);

    @Autowired
    private MockMvc mockMvc;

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

    @Autowired
    private DuenoService duenoService;

    @Autowired
    private VentasReporteBuilder ventasReporteBuilder;

    @Autowired
    private EstadisticasVentasService estadisticasVentasService;

    @Autowired
    private FacturacionService facturacionService;

    @Autowired
    private ConfiguracionService configuracionService;

    private Veterinario veterinario;

    @BeforeEach
    void autenticarPersonal() {
        autenticarComo("fase4.vet@vetopia.com", "VETERINARIO");
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("T4.6: el historial responde PDF y XLSX con Content-Disposition seguro")
    void historialPdfYExcel() throws Exception {
        Dueno dueno = crearDueno("9200000001", "fase4.historial@vetopia.com", "3920000001");
        Mascota mascota = crearMascota(dueno, "Firulais Fase4");

        mockMvc.perform(get("/api/reportes/mascotas/{id}/historial", mascota.getId())
                .param("formato", "pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("historial_firulais_fase4_")))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());

        mockMvc.perform(get("/api/reportes/mascotas/{id}/historial", mascota.getId())
                .param("formato", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString(".xlsx")))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());
    }

    @Test
    @DisplayName("T4.7: mascota inexistente devuelve 404 y formato inválido devuelve 400")
    void historialErrores() throws Exception {
        Dueno dueno = crearDueno("9200000002", "fase4.errores@vetopia.com", "3920000002");
        Mascota mascota = crearMascota(dueno, "Mascota Errores");

        mockMvc.perform(get("/api/reportes/mascotas/{id}/historial", 999999999L))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/reportes/mascotas/{id}/historial", mascota.getId())
                .param("formato", "csv"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("T4.8: un dueño solo exporta el historial de sus mascotas")
    void historialRespetaPropiedad() throws Exception {
        Dueno dueno = crearDueno("9200000003", "fase4.dueno@vetopia.com", "3920000003");
        Dueno otro = crearDueno("9200000004", "fase4.otro@vetopia.com", "3920000004");
        Mascota propia = crearMascota(dueno, "Propia Fase4");
        Mascota ajena = crearMascota(otro, "Ajena Fase4");
        autenticarComo("fase4.dueno@vetopia.com", "DUENO");

        assertThat(duenoService.obtenerPorCorreo("fase4.dueno@vetopia.com").getId())
                .isEqualTo(dueno.getId());
        mockMvc.perform(get("/api/reportes/mascotas/{id}/historial", propia.getId()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reportes/mascotas/{id}/historial", ajena.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("T4.9: ventas rechaza mes inválido y futuro, pero acepta un mes vacío")
    void ventasParametros() throws Exception {
        autenticarComo("fase4.admin@vetopia.com", "ADMIN");
        YearMonth futuro = YearMonth.now(ZoneId.of("America/Bogota")).plusMonths(1);

        mockMvc.perform(get("/api/reportes/ventas").param("mes", "13"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/reportes/ventas")
                .param("mes", String.valueOf(futuro.getMonthValue()))
                .param("anio", String.valueOf(futuro.getYear())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/reportes/ventas")
                .param("mes", String.valueOf(MES_VACIO.getMonthValue()))
                .param("anio", String.valueOf(MES_VACIO.getYear())))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(
                        new String(result.getResponse().getContentAsByteArray(), 0, 4,
                                StandardCharsets.ISO_8859_1)).isEqualTo("%PDF"));
    }

    @Test
    @DisplayName("T4.10: los totales del reporte coinciden con el servicio compartido del dashboard")
    void ventasCoherentesConDashboard() {
        Droga droga = crearDroga("000 Droga Ventas Fase4", 100L, 300L, 50, 10);
        Mascota mascota = crearMascota(
                crearDueno("9200000005", "fase4.ventas@vetopia.com", "3920000005"), "Ventas Fase4");
        crearTratamiento(mascota, droga, MES_PRUEBA.atDay(5), 500L);
        crearTratamiento(mascota, droga, MES_PRUEBA.atDay(10), 700L);

        LocalDate inicio = MES_PRUEBA.atDay(1);
        LocalDate fin = MES_PRUEBA.atEndOfMonth();
        long ventas = estadisticasVentasService.ventasEntre(inicio, fin);
        long ganancias = estadisticasVentasService.gananciasEntre(inicio, fin);
        assertThat(ventas).isEqualTo(600L);
        assertThat(ganancias).isEqualTo(400L);

        ReporteTabular reporte = ventasReporteBuilder.construir(
                MES_PRUEBA.getMonthValue(), MES_PRUEBA.getYear());
        assertThat(valor(reporte, "Ventas por medicamentos")).isEqualTo(600L);
        assertThat(valor(reporte, "Ganancia")).isEqualTo(400L);
    }

    @Test
    @DisplayName("T4.11: el inventario pone primero y resalta los medicamentos bajo umbral")
    void inventarioBajoUmbralPrimero() throws Exception {
        autenticarComo("fase4.admin@vetopia.com", "ADMIN");
        crearDroga("000 Bajo Fase4", 100L, 300L, 2, 10);
        crearDroga("ZZZ Ok Fase4", 50L, 90L, 20, 5);

        mockMvc.perform(get("/api/reportes/inventario").param("formato", "xlsx"))
                .andExpect(status().isOk());

        ReporteTabular reporte = inventarioReporteBuilder().construir();
        var seccion = reporte.secciones().get(0);
        assertThat(seccion.filas().get(0).get(0)).isEqualTo("000 Bajo Fase4");
        assertThat(seccion.filasResaltadas()).contains(0);
        assertThat(((Number) seccion.filas().get(0).get(7)).longValue()).isEqualTo(200L);
        assertThat(((Number) seccion.filaTotales().get(7)).longValue())
                .isGreaterThanOrEqualTo(200L);
    }

    @Test
    @DisplayName("T4.13: el PDF de factura sigue generándose tras el refactor compartido")
    void facturaPdfSigueFuncionando() throws Exception {
        configuracionService.actualizarTarifaDiaria(50_000L);
        Dueno dueno = crearDueno("9200000006", "fase4.factura@vetopia.com", "3920000006");
        Mascota mascota = crearMascota(dueno, "Factura Fase4");
        var factura = facturacionService.darDeAltaYFacturar(mascota.getId());

        mockMvc.perform(get("/api/facturas/{id}/pdf", factura.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(result -> assertThat(
                        new String(result.getResponse().getContentAsByteArray(), 0, 4,
                                StandardCharsets.ISO_8859_1)).isEqualTo("%PDF"));
    }

    @Test
    @DisplayName("T4.14: veterinario y cliente reciben 403 en ventas e inventario")
    void rolesAdministrativos() throws Exception {
        autenticarComo("fase4.vet@vetopia.com", "VETERINARIO");
        mockMvc.perform(get("/api/reportes/ventas")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reportes/inventario")).andExpect(status().isForbidden());

        autenticarComo("fase4.cliente@vetopia.com", "DUENO");
        mockMvc.perform(get("/api/reportes/ventas")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reportes/inventario")).andExpect(status().isForbidden());
    }

    @Autowired
    private com.vetopia.reportes.service.InventarioReporteBuilder inventarioBuilder;

    private com.vetopia.reportes.service.InventarioReporteBuilder inventarioReporteBuilder() {
        return inventarioBuilder;
    }

    private Object valor(ReporteTabular reporte, String etiqueta) {
        return reporte.datos().stream()
                .filter(dato -> etiqueta.equals(dato.etiqueta()))
                .map(Dato::valor)
                .findFirst()
                .orElseThrow();
    }

    private void autenticarComo(String correo, String rol) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(correo, "clave",
                        List.of(new SimpleGrantedAuthority(rol))));
    }

    private Droga crearDroga(String nombre, long compra, long venta, int disponibles, int umbral) {
        return drogaRepository.save(Droga.builder()
                .nombre(nombre)
                .precioCompra(compra)
                .precioVenta(venta)
                .unidadesDisponibles(disponibles)
                .unidadesVendidas(0)
                .umbralMinimo(umbral)
                .build());
    }

    private Dueno crearDueno(String cedula, String correo, String celular) {
        return duenoRepository.save(Dueno.builder()
                .cedula(cedula)
                .nombre("Dueno Fase 4")
                .correo(correo)
                .contrasena("clave123")
                .celular(celular)
                .build());
    }

    private Mascota crearMascota(Dueno dueno, String nombre) {
        return mascotaRepository.save(Mascota.builder()
                .nombre(nombre)
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(3.0)
                .sexo(DominioSexo.HEMBRA)
                .pesoKg(9.0)
                .color("Cafe")
                .fechaIngreso(LocalDate.now().minusDays(1))
                .dueno(dueno)
                .estado(DominioEstado.ACTIVO)
                .build());
    }

    private void crearTratamiento(Mascota mascota, Droga droga, LocalDate fecha, long precio) {
        if (veterinario == null) {
            veterinario = veterinarioRepository.save(Veterinario.builder()
                    .cedula("9290000099")
                    .nombre("Veterinario Fase 4")
                    .correo("fase4.tratamiento@vetopia.com")
                    .contrasena("vet123")
                    .especialidad("Medicina General")
                    .numeroAtenciones(0)
                    .estado(DominioEstado.ACTIVO)
                    .build());
        }
        tratamientoRepository.save(Tratamiento.builder()
                .fecha(fecha)
                .mascota(mascota)
                .veterinario(veterinario)
                .droga(droga)
                .titulo("Tratamiento Fase 4")
                .descripcion("Prueba de reportes")
                .completado(true)
                .precioUnitario(precio)
                .build());
    }
}
