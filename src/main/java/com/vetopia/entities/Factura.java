package com.vetopia.entities;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.vetopia.entities.mascota.Mascota;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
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

    /** Tratamientos facturados en esta hospitalización. */
    @Builder.Default
    @JsonIgnore
    @ToString.Exclude
    @OneToMany(mappedBy = "factura")
    private List<Tratamiento> tratamientos = new ArrayList<>();
}
