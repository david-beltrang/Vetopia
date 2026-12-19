package com.vetopia.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.vetopia.entities.Dueno;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.notificaciones.repository.NotificacionEmailRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.service.mascota.MascotaService;

/** T3.10: con {@code app.mail.enabled=false} no se registra ni se envía nada. */
@SpringBootTest(properties = "app.mail.enabled=false")
@ActiveProfiles("test")
class Fase3CorreoDesactivadoTest {

    private static final AtomicInteger SECUENCIA = new AtomicInteger();

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private NotificacionEmailRepository notificacionRepository;

    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    private Long mascotaId;
    private Long duenoId;

    @AfterEach
    void limpiarDatos() {
        if (mascotaId != null) {
            notificacionRepository.deleteByMascotaId(mascotaId);
        }
        if (mascotaId != null) {
            mascotaRepository.deleteById(mascotaId);
        }
        if (duenoId != null) {
            duenoRepository.deleteById(duenoId);
        }
    }

    @Test
    @DisplayName("T3.10: el correo desactivado no crea notificaciones")
    void correoDesactivadoNoRegistraNada() {
        int numero = SECUENCIA.incrementAndGet();
        Dueno dueno = duenoRepository.save(Dueno.builder()
                .cedula(String.valueOf(8100000000L + numero))
                .nombre("Dueño Correo Apagado " + numero)
                .correo(numero + "-f3.off@vetopia.com")
                .contrasena("clave123")
                .celular(String.valueOf(3900000000L + numero))
                .build());
        duenoId = dueno.getId();

        Mascota registrada = mascotaService.registrarMascota(Mascota.builder()
                .nombre("Paciente Sin Correo")
                .especie(DominioEspecie.GATO)
                .raza("Criollo")
                .edad(2.0)
                .sexo(DominioSexo.MACHO)
                .pesoKg(4.0)
                .color("Gris")
                .fechaIngreso(LocalDate.now())
                .build(), dueno.getId(), null);
        mascotaId = registrada.getId();

        assertThat(notificacionRepository.existsByMascotaId(mascotaId)).isFalse();
    }
}
