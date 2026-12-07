package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "detalle_compra")
public class DetalleCompra implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "compra_id", nullable = false)
    @NotNull(message = "{validacion.el.detalle.debe.estar.asociado.a.una.compra}")
    private Compra compra;

    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.un.producto}")
    private Producto producto;

    @Column(nullable = false)
    @NotNull(message = "{validacion.debe.indicar.la.cantidad}")
    @Min(value = 1,message = "{validacion.la.cantidad.debe.ser.mayor.que.cero}")
    private Integer cantidad;

    @Column(name = "costo_unitario",nullable = false,precision = 12,scale = 2)
    @NotNull(message = "{validacion.debe.indicar.el.costo.unitario}")
    @DecimalMin(value = "0.00",message = "{validacion.el.costo.unitario.no.puede.ser.negativo}")
    @Digits(integer = 10,fraction = 2,message = "{validacion.el.costo.unitario.admite.hasta.10.enteros.y.2.decimales}")
    private BigDecimal costoUnitario;
}