package com.vetopia.entities;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(exclude = {"tratamientos"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
public class Droga {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 100, nullable = false)
    private String nombre;
    /** Precio de compra en pesos colombianos (valor entero, sin decimales). */
    @Builder.Default
    @Column(nullable = false)
    private Long precioCompra = 0L;
    /** Precio de venta en pesos colombianos (valor entero, sin decimales). */
    @Builder.Default
    @Column(nullable = false)
    private Long precioVenta = 0L;
    @Builder.Default
    @Column(nullable = false)
    private Integer unidadesDisponibles = 0;
    @Builder.Default
    @Column(nullable = false)
    private Integer unidadesVendidas = 0;
    /** Cantidad mínima de unidades disponibles antes de generar una alerta. */
    @Builder.Default
    @Min(0)
    @Column(nullable = false)
    private Integer umbralMinimo = 10;

    // Relación 1-n con Tratamiento: mappedBy apunta a "droga" en Tratamiento
    // dueño de la FK. Con cascade, al borrar la droga se borran sus tratamientos
    @Builder.Default
    @JsonIgnore 
    @OneToMany(mappedBy = "droga")
    private List<Tratamiento> tratamientos = new ArrayList<>();

    // Constructor adicional para crear una Droga con atributos específicos
    public Droga(String nombre, Long precioCompra, Long precioVenta, Integer unidadesDisponibles, Integer unidadesVendidas) {
        this.nombre = nombre;
        this.precioCompra = precioCompra;
        this.precioVenta = precioVenta;
        this.unidadesDisponibles = unidadesDisponibles;
        this.unidadesVendidas = unidadesVendidas;
        this.umbralMinimo = 10;
    }
}