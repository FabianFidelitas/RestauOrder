package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "movimiento_inventario")
public class MovimientoInventario implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "inventario_id", nullable = false)
    @NotNull(message = "Debe indicar el inventario.")
    private Inventario inventario;

    @ManyToOne
    @JoinColumn(name = "empleado_id", nullable = false)
    @NotNull(message = "Debe indicar el empleado responsable.")
    private Empleado empleado;

    @ManyToOne
    @JoinColumn(name = "compra_id")
    private Compra compra;

    @ManyToOne
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @Column(nullable = false, length = 30)
    @NotBlank(message = "El tipo de movimiento es obligatorio.")
    @Pattern(regexp = "ENTRADA_COMPRA|SALIDA_PEDIDO|AJUSTE_ENTRADA|AJUSTE_SALIDA|DEVOLUCION",message = "El tipo de movimiento no es válido.")
    private String tipo;

    @Column(nullable = false)
    @NotNull(message = "Debe indicar la cantidad.")
    @Min(value = 1,message = "La cantidad debe ser mayor que cero.")
    private Integer cantidad;

    @Column(name = "stock_anterior", nullable = false)
    @NotNull(message = "Debe indicar las existencias anteriores.")
    @Min(value = 0,message = "Las existencias anteriores no pueden ser negativas.")
    private Integer stockAnterior;

    @Column(name = "stock_nuevo", nullable = false)
    @NotNull(message = "Debe indicar las existencias nuevas.")
    @Min(value = 0,message = "Las existencias nuevas no pueden ser negativas.")
    private Integer stockNuevo;

    @Column(name = "fecha_hora", nullable = false)
    @NotNull(message = "La fecha del movimiento es obligatoria.")
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(length = 255)
    @Size(max = 255,message = "La observación no puede superar los 255 caracteres.")
    private String observacion;
}