package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pago")
public class Pago implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "pedido_id", nullable = false)
    @NotNull(message = "El pago debe estar asociado a un pedido.")
    private Pedido pedido;

    @Column(name = "metodo_pago", nullable = false, length = 20)
    @NotBlank(message = "Debe seleccionar un método de pago.")
    @Pattern(regexp = "EFECTIVO|TARJETA|SINPE|TRANSFERENCIA",message = "El método de pago no es válido.")
    private String metodoPago = "EFECTIVO";

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "Debe indicar el monto del pago.")
    @DecimalMin(value = "0.00",inclusive = false,message = "El monto del pago debe ser mayor que cero.")
    @Digits(integer = 10,fraction = 2,message = "El monto admite hasta 10 enteros y 2 decimales.")
    private BigDecimal monto;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "Debe indicar la propina.")
    @DecimalMin(value = "0.00",message = "La propina no puede ser negativa.")
    @Digits(integer = 10,fraction = 2,message = "La propina admite hasta 10 enteros y 2 decimales.")
    private BigDecimal propina = BigDecimal.ZERO;

    @Column(name = "fecha_hora", nullable = false)
    @NotNull(message = "La fecha del pago es obligatoria.")
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(length = 100)
    @Size(max = 100,message = "La referencia no puede superar los 100 caracteres.")
    private String referencia;
}