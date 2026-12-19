package com.vetopia.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Droga;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEspecie;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.entities.mascota.dominio_attr.DominioSexo;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;

/** T4.12: contexto aparte con un límite de filas bajo para forzar el 422. */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@TestPropertySource(properties = "app.reportes.max-filas=1")
@Transactional
class Fase4LimiteFilasTest {

    private static final YearMonth MES_PRUEBA = YearMonth.of(2021, 6);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private DrogaRepository drogaRepository;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @BeforeEach
    void autenticarAdmin() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("fase4.admin@vetopia.com", "clave",
                        List.of(new SimpleGrantedAuthority("ADMIN"))));
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("T4.12: superar app.reportes.max-filas devuelve 422 con mensaje claro")
    void limiteDeFilas() throws Exception {
        Droga droga = drogaRepository.save(Droga.builder()
                .nombre("Droga Limite Fase4")
                .precioCompra(100L)
                .precioVenta(300L)
                .unidadesDisponibles(50)
                .unidadesVendidas(0)
                .umbralMinimo(5)
                .build());
        Dueno dueno = duenoRepository.save(Dueno.builder()
                .cedula("9200000007")
                .nombre("Dueno Limite")
                .correo("fase4.limite@vetopia.com")
                .contrasena("clave123")
                .celular("3920000007")
                .build());
        Mascota mascota = mascotaRepository.save(Mascota.builder()
                .nombre("Limite Fase4")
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
        for (int i = 0; i < 2; i++) {
            tratamientoRepository.save(Tratamiento.builder()
                    .fecha(MES_PRUEBA.atDay(5 + i))
                    .mascota(mascota)
                    .droga(droga)
                    .titulo("Tratamiento Limite")
                    .descripcion("Prueba de límite")
                    .completado(true)
                    .precioUnitario(300L)
                    .build());
        }

        mockMvc.perform(get("/api/reportes/ventas")
                .param("mes", String.valueOf(MES_PRUEBA.getMonthValue()))
                .param("anio", String.valueOf(MES_PRUEBA.getYear())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El reporte supera el máximo de filas; reduce el rango"));
    }
}
