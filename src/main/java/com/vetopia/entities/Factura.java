package com.vetopia.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.vetopia.entities.mascota.Mascota;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Factura emitida al dar de alta una hospitalización. Todos los importes son Long (COP). */
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "facturas")
public class Factura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ToString.Exclude
    @ManyToOne(optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "mascota_id", nullable = false)
    private Mascota mascota;

    @Column(nullable = false)
    private LocalDate fechaEmision;

    @Column(nullable = false)
    private int diasEstadia;

    /** Tarifa diaria copiada al emitir; no cambia si la configuración se modifica. */
    @Column(nullable = false)
    private Long tarifaDiaria;

    @Column(nullable = false)
    private Long subtotalEstadia;

    @Column(nullable = false)
    private Long subtotalTratamientos;

    @Column(nullable = false)
    private Long total;

    /** Estado del cobro de la factura hacia el cliente. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EstadoCobro estadoCobro = EstadoCobro.PENDIENTE;

    /** Momento en que se envió la cuenta de cobro al correo del dueño. */
    private LocalDateTime fechaEnvioCuenta;

    /** Cantidad de envíos de la cuenta, incluidos los reenvíos manuales. */
    @Builder.Default
    private int intentosEnvio = 0;

    /** Momento en que el backend confirmó el pago simulado. */
    private LocalDateTime fechaPago;

    /** Referencia única del pago simulado; permite responder pagos repetidos. */
    private String referenciaPago;

    /** Valor confirmado por el backend. Debe coincidir con {@code total}. */
    private Long valorPagado;

    /** Control de concurrencia para no duplicar un pago por doble clic. */
    @Version
    private Long version;

    /** Factura sembrada solo para demostración; se excluye del resumen administrativo. */
    @Builder.Default
    @Column(nullable = false)
    private boolean esDemo = false;

    /** Tratamientos facturados en esta hospitalización. */
    @Builder.Default
    @JsonIgnore
    @ToString.Exclude
    @OneToMany(mappedBy = "factura")
    private List<Tratamiento> tratamientos = new ArrayList<>();
}
