package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inventario",uniqueConstraints = {@UniqueConstraint(name = "uk_inventario_sucursal_producto",columnNames = {"sucursal_id", "producto_id"})})
public class Inventario implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "sucursal_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.sucursal}")
    private Sucursal sucursal;

    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.un.producto}")
    private Producto producto;

    @Column(nullable = false)
    @NotNull(message = "{validacion.debe.indicar.las.existencias}")
    @Min(
            value = 0,
            message = "{validacion.las.existencias.no.pueden.ser.negativas}"
    )
    private Integer existencias = 0;

    @Column(name = "stock_minimo", nullable = false)
    @NotNull(message = "{validacion.debe.indicar.el.stock.minimo}")
    @Min(
            value = 0,
            message = "{validacion.el.stock.minimo.no.puede.ser.negativo}"
    )
    private Integer stockMinimo = 5;

    @OneToMany(mappedBy = "inventario")
    private List<MovimientoInventario> movimientos;
}