package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "producto",uniqueConstraints = {@UniqueConstraint(columnNames = {"empresa_id", "nombre"})})
public class Producto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @org.hibernate.annotations.Formula("(imagen IS NOT NULL)")
    private boolean tieneImagen;

    @ManyToOne
    @JoinColumn(name = "empresa_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.empresa}")
    private Empresa empresa;

    @ManyToOne
    @JoinColumn(name = "categoria_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.categoria}")
    private Categoria categoria;

    @Column(nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.nombre.del.producto.es.obligatorio}")
    @Size(max = 100,message = "{validacion.el.nombre.no.puede.superar.los.100.caracteres}")
    private String nombre;

    @Column(length = 255)
    @Size(max = 255,message = "{validacion.la.descripcion.no.puede.superar.los.255.caracteres}")
    private String descripcion;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "{validacion.debe.indicar.el.precio}")
    @DecimalMin(value = "0.00",message = "{validacion.el.precio.no.puede.ser.negativo}")
    @Digits(integer = 10,fraction = 2,message = "{validacion.el.precio.admite.hasta.10.enteros.y.2.decimales}")
    private BigDecimal precio;

    @Column(name = "impuesto_pct",nullable = false,precision = 5,scale = 2)
    @NotNull(message = "{validacion.debe.indicar.el.porcentaje.de.impuesto}")
    @DecimalMin(value = "0.00",message = "{validacion.el.impuesto.no.puede.ser.negativo}")
    @DecimalMax(value = "100.00",message = "{validacion.el.impuesto.no.puede.superar.el.100}")
    @Digits(integer = 3,fraction = 2,message = "{validacion.el.impuesto.admite.hasta.3.enteros.y.2.decimales}")
    private BigDecimal impuestoPct = new BigDecimal("13.00");

    @Column(nullable = false)
    private boolean activo = true;
}