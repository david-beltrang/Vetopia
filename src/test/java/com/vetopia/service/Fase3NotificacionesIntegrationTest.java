package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import com.vetopia.entities.Droga;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.Factura;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.Veterinario;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.exception.ReglaNegocioException;
import com.vetopia.notificaciones.dto.ContextoCorreo;
import com.vetopia.notificaciones.dto.DatosClinicaCorreo;
import com.vetopia.notificaciones.dto.TratamientoCorreo;
import com.vetopia.notificaciones.evento.MascotaRegistradaEvent;
import com.vetopia.notificaciones.model.EstadoNotificacion;
import com.vetopia.notificaciones.model.NotificacionEmail;
import com.vetopia.notificaciones.model.TipoNotificacion;
import com.vetopia.notificaciones.repository.NotificacionEmailRepository;
import com.vetopia.notificaciones.service.NotificacionService;
import com.vetopia.notificaciones.service.PlantillaCorreoService;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.repository.VeterinarioRepository;
import com.vetopia.service.dueno.DuenoService;
import com.vetopia.service.facturacion.ConfiguracionService;
import com.vetopia.service.facturacion.FacturacionService;
import com.vetopia.service.mascota.MascotaService;
import com.vetopia.service.tratamiento.TratamientoService;

import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;

/**
 * Pruebas de integración de la Fase 3. No se anota con @Transactional: los eventos
 * AFTER_COMMIT solo se disparan si la operación se confirma realmente. Cada
 * prueba crea y elimina sus propios datos.
 */
@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import({ Fase3NotificacionesIntegrationTest.ExecutorSincronoConfig.class,
        Fase3NotificacionesIntegrationTest.PublicadorConfig.class })
class Fase3NotificacionesIntegrationTest {

    private static final AtomicInteger SECUENCIA = new AtomicInteger();
    /** Puerto fijo elegido al arrancar: así stop()/start() no cambia el destino del SMTP. */
    private static final int PUERTO_SMTP = reservarPuerto();
    private static final GreenMail SMTP =
            new GreenMail(new ServerSetup(PUERTO_SMTP, "127.0.0.1", ServerSetup.PROTOCOL_SMTP));

    static {
        SMTP.start();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private TratamientoService tratamientoService;

    @Autowired
    private FacturacionService facturacionService;

    @Autowired
    private ConfiguracionService configuracionService;

    @Autowired
    private DuenoService duenoService;

    @Autowired
    private NotificacionService notificacionService;

    @Autowired
    private PlantillaCorreoService plantillaService;

    @Autowired
    private NotificacionEmailRepository notificacionRepository;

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
    private PublicadorConFallo publicadorConFallo;

    private Long tarifaOriginal;
    private final Set<Long> duenosCreados = new LinkedHashSet<>();
    private final Set<Long> mascotasCreadas = new LinkedHashSet<>();
    private final Set<Long> tratamientosCreados = new LinkedHashSet<>();
    private final Set<Long> facturasCreadas = new LinkedHashSet<>();
    private final Set<Long> drogasCreadas = new LinkedHashSet<>();
    private final Set<Long> veterinariosCreados = new LinkedHashSet<>();
    private final List<Long> notificacionesCreadas = new ArrayList<>();

    /** Ejecutor sincrónico para que las aserciones sobre el correo sean deterministas. */
    @TestConfiguration
    static class ExecutorSincronoConfig {
        @Bean(name = "emailExecutor")
        @Primary
        Executor emailExecutorSincrono() {
            return new SyncTaskExecutor();
        }
    }

    /** Bean auxiliar que publica un evento y luego revierte la transacción. */
    static class PublicadorConFallo {
        private final ApplicationEventPublisher publisher;

        PublicadorConFallo(ApplicationEventPublisher publisher) {
            this.publisher = publisher;
        }

        @Transactional
        public void publicarYFallar(Long mascotaId) {
            publisher.publishEvent(new MascotaRegistradaEvent(mascotaId));
            throw new IllegalStateException("Falla provocada después de publicar");
        }
    }

    /** Registra el bean auxiliar de rollback. */
    @TestConfiguration
    static class PublicadorConfig {
        @Bean
        PublicadorConFallo publicadorConFallo(ApplicationEventPublisher publisher) {
            return new PublicadorConFallo(publisher);
        }
    }

    @DynamicPropertySource
    static void configurarSmtp(DynamicPropertyRegistry registro) {
        registro.add("spring.mail.host", () -> "127.0.0.1");
        registro.add("spring.mail.port", () -> PUERTO_SMTP);
        registro.add("spring.mail.properties.mail.smtp.auth", () -> "false");
        registro.add("spring.mail.properties.mail.smtp.starttls.enable", () -> "false");
        registro.add("app.mail.enabled", () -> "true");
    }

    @BeforeEach
    void preparar() throws Exception {
        tarifaOriginal = configuracionService.obtenerTarifaDiaria();
        limpiarBuzon();
    }

    @AfterEach
    void limpiarDatos() throws Exception {
        configuracionService.actualizarTarifaDiaria(tarifaOriginal);
        notificacionRepository.deleteAllById(notificacionesCreadas);
        for (Long mascotaId : mascotasCreadas) {
            notificacionRepository.deleteByMascotaId(mascotaId);
        }
        facturaRepository.deleteAllById(facturasCreadas);
        tratamientoRepository.deleteAllById(tratamientosCreados);
        mascotaRepository.deleteAllById(mascotasCreadas);
        duenoRepository.deleteAllById(duenosCreados);
        drogaRepository.deleteAllById(drogasCreadas);
        veterinarioRepository.deleteAllById(veterinariosCreados);
        limpiarBuzon();
    }

    @AfterAll
    static void detenerSmtp() {
        SMTP.stop();
    }

    @Test
    @DisplayName("T3.1: registrar una mascota envía un correo con su nombre en el asunto")
    void registrarMascotaEnvíaCorreo() throws MessagingException {
        Dueno dueno = crearDueno("f3.registro@vetopia.com");
        Mascota mascota = nuevaMascota("Firulais Registro");

        Mascota registrada = mascotaService.registrarMascota(mascota, dueno.getId(), null);
        mascotasCreadas.add(registrada.getId());

        assertThat(SMTP.getReceivedMessages()).hasSize(1);
        assertThat(SMTP.getReceivedMessages()[0].getSubject()).contains("Firulais Registro");
        List<NotificacionEmail> registros = notificacionRepository.findAll();
        assertThat(registros).extracting(NotificacionEmail::getEstado)
                .contains(EstadoNotificacion.ENVIADO);
        registros.forEach(registro -> notificacionesCreadas.add(registro.getId()));
    }

    @Test
    @DisplayName("T3.2: dos tratamientos el mismo día generan un solo correo")
    void tratamientoDiarioSeAgrupa() {
        Dueno dueno = crearDueno("f3.tratamiento@vetopia.com");
        Mascota mascota = guardarMascota(dueno, "Paciente Tratamiento", LocalDate.now());
        Veterinario veterinario = crearVeterinario();
        Droga droga = crearDroga();

        tratamientoService.asignarTratamiento(nuevoTratamiento(mascota, veterinario, droga), veterinario.getId());
        tratamientoService.asignarTratamiento(nuevoTratamiento(mascota, veterinario, droga), veterinario.getId());

        assertThat(SMTP.getReceivedMessages()).hasSize(1);
        List<NotificacionEmail> registros = notificacionRepository.findAll();
        assertThat(registros).hasSize(1);
        assertThat(registros.get(0).getTipo()).isEqualTo(TipoNotificacion.TRATAMIENTO_APLICADO);
        registros.forEach(registro -> notificacionesCreadas.add(registro.getId()));
    }

    @Test
    @DisplayName("T3.3: el alta Envía correo con la factura PDF adjunta")
    void altaAdjuntaFacturaPdf() throws MessagingException, IOException {
        configuracionService.actualizarTarifaDiaria(50000L);
        Dueno dueno = crearDueno("f3.alta@vetopia.com");
        Mascota mascota = guardarMascota(dueno, "Paciente Alta", LocalDate.now().minusDays(2));

        Factura factura = facturacionService.darDeAltaYFacturar(mascota.getId());
        facturasCreadas.add(factura.getId());

        assertThat(SMTP.getReceivedMessages()).hasSize(1);
        MimeMessage mensaje = SMTP.getReceivedMessages()[0];
        assertThat(mensaje.getSubject()).contains("lista para ser recogida");
        assertThat(mensaje.getContent()).isNotNull();
        byte[] pdf = buscarAdjunto(mensaje, "factura-" + factura.getId() + ".pdf");
        assertThat(pdf).isNotNull();
        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        notificacionRepository.findAll().forEach(registro -> notificacionesCreadas.add(registro.getId()));
    }

    @Test
    @DisplayName("T3.4: un fallo SMTP no revierte el registro y deja la notificación FALLIDO")
    void falloSmtpNoAfectaNegocio() {
        Dueno dueno = crearDueno("f3.fallo@vetopia.com");
        SMTP.stop();
        try {
            Mascota registrada = mascotaService.registrarMascota(
                    nuevaMascota("Paciente Fallo SMTP"), dueno.getId(), null);
            mascotasCreadas.add(registrada.getId());
        } finally {
            SMTP.start();
        }

        assertThat(mascotaRepository.findByDueno_Id(dueno.getId())).hasSize(1);
        List<NotificacionEmail> registros = notificacionRepository.findAll();
        assertThat(registros).hasSize(1);
        assertThat(registros.get(0).getEstado()).isEqualTo(EstadoNotificacion.FALLIDO);
        assertThat(registros.get(0).getIntentos()).isEqualTo(1);
        registros.forEach(registro -> notificacionesCreadas.add(registro.getId()));
    }

    @Test
    @DisplayName("T3.5: un evento publicado en una operación revertida no envía correo")
    void eventoRevertidoNoEnvíaCorreo() {
        Long mascotaInexistente = 987654321L;

        assertThatThrownBy(() -> publicadorConFallo.publicarYFallar(mascotaInexistente))
                .isInstanceOf(IllegalStateException.class);

        assertThat(SMTP.getReceivedMessages()).isEmpty();
        assertThat(notificacionRepository.existsByMascotaId(mascotaInexistente)).isFalse();
    }

    @Test
    @DisplayName("T3.6: un dueño sin correo válido genera una notificación OMITIDO")
    void duenoSinCorreoGeneraOmitido() {
        Dueno dueno = crearDueno("correo-invalido");

        Mascota registrada = mascotaService.registrarMascota(
                nuevaMascota("Paciente Sin Correo"), dueno.getId(), null);
        mascotasCreadas.add(registrada.getId());

        assertThat(SMTP.getReceivedMessages()).isEmpty();
        List<NotificacionEmail> registros = notificacionRepository.findAll();
        assertThat(registros).hasSize(1);
        assertThat(registros.get(0).getEstado()).isEqualTo(EstadoNotificacion.OMITIDO);
        assertThat(registros.get(0).getMensajeError()).contains("correo válido");
        registros.forEach(registro -> notificacionesCreadas.add(registro.getId()));
    }

    @Test
    @DisplayName("T3.7: el nombre de la mascota se escapa en el HTML del correo")
    void nombreConScriptSeEscapa() throws Exception {
        Dueno dueno = crearDueno("f3.xss@vetopia.com");
        String nombrePeligroso = "<script>alert(1)</script>";

        mascotaService.registrarMascota(nuevaMascota(nombrePeligroso), dueno.getId(), null);

        assertThat(SMTP.getReceivedMessages()).hasSize(1);
        String cuerpo = new String(SMTP.getReceivedMessages()[0].getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);
        assertThat(cuerpo).contains("&lt;script&gt;");
        assertThat(cuerpo).doesNotContain(nombrePeligroso);
        notificacionRepository.findAll().forEach(registro -> notificacionesCreadas.add(registro.getId()));
    }

    @Test
    @DisplayName("T3.8: un fallo se reintenta y un registro con intentos agotados no se reintenta")
    void reintentoDeFallidos() {
        Dueno dueno = crearDueno("f3.reintento@vetopia.com");
        SMTP.stop();
        try {
            mascotaService.registrarMascota(nuevaMascota("Paciente Reintento"), dueno.getId(), null);
        } finally {
            SMTP.start();
        }
        NotificacionEmail fallida = notificacionRepository.findAll().get(0);
        notificacionesCreadas.add(fallida.getId());

        NotificacionEmail reintentada = notificacionService.reintentar(fallida.getId());

        assertThat(reintentada.getEstado()).isEqualTo(EstadoNotificacion.ENVIADO);
        assertThat(reintentada.getIntentos()).isEqualTo(2);
        assertThat(SMTP.getReceivedMessages()).hasSize(1);

        NotificacionEmail agotada = notificacionRepository.save(NotificacionEmail.builder()
                .tipo(TipoNotificacion.MASCOTA_REGISTRADA)
                .estado(EstadoNotificacion.FALLIDO)
                .asunto("Agotada")
                .mascotaId(999L)
                .mascotaNombre("Agotada")
                .fechaCreacion(LocalDateTime.now())
                .intentos(3)
                .build());
        notificacionesCreadas.add(agotada.getId());

        assertThatThrownBy(() -> notificacionService.reintentar(agotada.getId()))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("T3.9: el endpoint admin pagina y filtra por estado y tipo")
    void endpointListaConFiltros() throws Exception {
        NotificacionEmail enviada = guardarNotificacion(TipoNotificacion.MASCOTA_REGISTRADA,
                EstadoNotificacion.ENVIADO, 111L);
        guardarNotificacion(TipoNotificacion.TRATAMIENTO_APLICADO, EstadoNotificacion.FALLIDO, 222L);

        mockMvc.perform(get("/api/admin/notificaciones")
                .param("page", "0").param("size", "1")
                .param("estado", "ENVIADO").param("tipo", "MASCOTA_REGISTRADA")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido.length()").value(1))
                .andExpect(jsonPath("$.contenido[0].id").value(enviada.getId()))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.tamano").value(1));
    }

    @Test
    @DisplayName("T3.11: las tres plantillas HTML y texto contienen datos sin variables sin resolver")
    void plantillasContienenDatos() {
        List<TratamientoCorreo> tratamientos =
                List.of(new TratamientoCorreo("Vacuna", "10:30", "Dra. López"));
        for (TipoNotificacion tipo : TipoNotificacion.values()) {
            ContextoCorreo contexto = new ContextoCorreo(
                    "Ana", "ana@vetopia.com", 42L, "Firulais", "Perro", "Criollo", "3 años", 9.0,
                    "En evaluación", LocalDate.of(2026, 1, 15), tratamientos, tipo,
                    tipo == TipoNotificacion.MASCOTA_ALTA ? 99L : null, 3, 150000L,
                    "http://localhost:4200",
                    new DatosClinicaCorreo("Vetopia", "+57 1 000 0000", "Bogotá"));

            var contenido = plantillaService.renderizarContexto(contexto);

            assertThat(contenido.html()).contains("Ana", "Firulais", "Bogotá");
            assertThat(contenido.texto()).contains("Ana", "Firulais", "Bogotá");
            assertThat(contenido.html()).doesNotContain("${");
            assertThat(contenido.texto()).doesNotContain("${");
            if (tipo == TipoNotificacion.TRATAMIENTO_APLICADO) {
                assertThat(contenido.html()).contains("Vacuna", "10:30", "Dra. López");
                assertThat(contenido.texto()).contains("Vacuna", "10:30", "Dra. López");
            }
            if (tipo == TipoNotificacion.MASCOTA_ALTA) {
                assertThat(contenido.html()).contains("Días de estadía", "Total facturado");
            }
        }
    }

    @Test
    @DisplayName("T3.12: eliminar un dueño conserva la notificación (referencia lógica sin FK)")
    void eliminarDuenoConservaNotificaciones() {
        Dueno dueno = crearDueno("f3.cascada@vetopia.com");
        Mascota registrada = mascotaService.registrarMascota(
                nuevaMascota("Paciente Cascada"), dueno.getId(), null);
        mascotasCreadas.add(registrada.getId());
        NotificacionEmail notificacion = notificacionRepository.findAll().get(0);
        notificacionesCreadas.add(notificacion.getId());

        duenoService.eliminarCliente(dueno.getId());

        assertThat(mascotaRepository.findById(registrada.getId())).isEmpty();
        assertThat(notificacionRepository.findById(notificacion.getId())).isPresent();
    }

    /** Reserva y libera un puerto local para que GreenMail lo reutilice tras reiniciarse. */
    private static int reservarPuerto() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    /** Busca un adjunto de forma recursiva: MIXED_RELATED anida las partes. */
    private byte[] buscarAdjunto(Part parte, String nombre) throws MessagingException, IOException {
        if (nombre.equals(parte.getFileName())) {
            return parte.getInputStream().readAllBytes();
        }
        Object contenido = parte.getContent();
        if (contenido instanceof Multipart multipart) {
            for (int indice = 0; indice < multipart.getCount(); indice++) {
                byte[] encontrado = buscarAdjunto(multipart.getBodyPart(indice), nombre);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    /** Crea un dueño con datos únicos y registra su id para la limpieza. */
    private Dueno crearDueno(String correo) {
        int numero = SECUENCIA.incrementAndGet();
        boolean correoValido = correo.contains("@");
        Dueno dueno = duenoRepository.save(Dueno.builder()
                .cedula(String.valueOf(8000000000L + numero))
                .nombre("Dueño Fase 3 " + numero)
                .correo(correoValido ? numero + "-" + correo : correo)
                .contrasena("clave123")
                .celular(String.valueOf(3900000000L + numero))
                .build());
        duenosCreados.add(dueno.getId());
        return dueno;
    }

    /** Construye una mascota lista para registrar mediante el servicio. */
    private Mascota nuevaMascota(String nombre) {
        return Mascota.builder()
                .nombre(nombre)
                .especie(DominioEspecie.PERRO)
                .raza("Criollo")
                .edad(3.0)
                .sexo(DominioSexo.HEMBRA)
                .pesoKg(9.0)
                .color("Cafe")
                .fechaIngreso(LocalDate.now())
                .build();
    }

    /** Guarda una mascota directamente cuando la prueba no versa sobre su registro. */
    private Mascota guardarMascota(Dueno dueno, String nombre, LocalDate fechaIngreso) {
        Mascota mascota = nuevaMascota(nombre);
        mascota.setDueno(dueno);
        mascota.setFechaIngreso(fechaIngreso);
        mascota.setEstado(DominioEstado.ACTIVO);
        Mascota guardada = mascotaRepository.save(mascota);
        mascotasCreadas.add(guardada.getId());
        return guardada;
    }

    /** Crea un veterinario de prueba. */
    private Veterinario crearVeterinario() {
        int numero = SECUENCIA.incrementAndGet();
        Veterinario veterinario = veterinarioRepository.save(Veterinario.builder()
                .cedula(String.valueOf(7000000000L + numero))
                .nombre("Veterinario Fase 3")
                .correo(numero + "-f3.vet@vetopia.com")
                .contrasena("vet123")
                .especialidad("Medicina General")
                .numeroAtenciones(0)
                .estado(DominioEstado.ACTIVO)
                .build());
        veterinariosCreados.add(veterinario.getId());
        return veterinario;
    }

    /** Crea una droga con unidades suficientes para dos tratamientos. */
    private Droga crearDroga() {
        Droga droga = drogaRepository.save(Droga.builder()
                .nombre("Droga Fase 3")
                .precioCompra(100L)
                .precioVenta(200L)
                .unidadesDisponibles(20)
                .unidadesVendidas(0)
                .build());
        drogasCreadas.add(droga.getId());
        return droga;
    }

    /** Arma un tratamiento para la mascota indicada. */
    private Tratamiento nuevoTratamiento(Mascota mascota, Veterinario veterinario, Droga droga) {
        return Tratamiento.builder()
                .fecha(LocalDate.now())
                .mascota(mascota)
                .veterinario(veterinario)
                .droga(droga)
                .titulo("Tratamiento Fase 3")
                .descripcion("Prueba de correo diario")
                .completado(true)
                .build();
    }

    /** Guarda una notificación directa para pruebas de listado y reintento. */
    private NotificacionEmail guardarNotificacion(TipoNotificacion tipo,
            EstadoNotificacion estado, Long mascotaId) {
        NotificacionEmail notificacion = notificacionRepository.save(NotificacionEmail.builder()
                .tipo(tipo)
                .estado(estado)
                .destinatario("f3@vetopia.com")
                .asunto("Prueba")
                .mascotaId(mascotaId)
                .mascotaNombre("Prueba")
                .fechaCreacion(LocalDateTime.now())
                .build());
        notificacionesCreadas.add(notificacion.getId());
        return notificacion;
    }

    /** Registra los tratamientos creados por el servicio para limpiarlos después. */
    private void registrarTratamientosCreados(Mascota mascota) {
        tratamientoRepository.findByMascotaId(mascota.getId())
                .forEach(tratamiento -> tratamientosCreados.add(tratamiento.getId()));
    }

    /** Envía a GreenMail los correos recibidos hasta ahora. */
    private void limpiarBuzon() throws Exception {
        SMTP.purgeEmailFromAllMailboxes();
    }
}
