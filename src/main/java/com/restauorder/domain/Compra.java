package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "compra")
public class Compra implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "sucursal_id", nullable = false)
    @NotNull(message = "Debe seleccionar una sucursal.")
    private Sucursal sucursal;

    @ManyToOne
    @JoinColumn(name = "proveedor_id", nullable = false)
    @NotNull(message = "Debe seleccionar un proveedor.")
    private Proveedor proveedor;

    @ManyToOne
    @JoinColumn(name = "empleado_id", nullable = false)
    @NotNull(message = "Debe seleccionar un empleado.")
    private Empleado empleado;

    @Column(name = "fecha_hora", nullable = false)
    @NotNull(message = "La fecha de la compra es obligatoria.")
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El subtotal es obligatorio.")
    @DecimalMin(value = "0.00",message = "El subtotal no puede ser negativo."
    )
    @Digits(integer = 10,fraction = 2,message = "El subtotal admite hasta 10 enteros y 2 decimales."
    )
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El impuesto es obligatorio.")
    @DecimalMin(value = "0.00",message = "El impuesto no puede ser negativo."
    )
    @Digits(integer = 10,fraction = 2,message = "El impuesto admite hasta 10 enteros y 2 decimales."
    )
    private BigDecimal impuesto = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El total es obligatorio.")
    @DecimalMin(value = "0.00",message = "El total no puede ser negativo."
    )
    @Digits(integer = 10,fraction = 2,message = "El total admite hasta 10 enteros y 2 decimales."
    )
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    @NotNull(message = "El estado de la compra es obligatorio.")
    @Pattern(regexp = "REGISTRADA|RECIBIDA|ANULADA",message = "El estado de la compra no es válido."
    )
    private String estado = "REGISTRADA";

    @OneToMany(mappedBy = "compra")
    private List<DetalleCompra> detalles;

    @OneToMany(mappedBy = "compra")
    private List<MovimientoInventario> movimientos;
}