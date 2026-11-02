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
@Table(name = "factura")
public class Factura implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "pedido_id", nullable = false, unique = true)
    @NotNull(message = "La factura debe estar asociada a un pedido.")
    private Pedido pedido;

    @Column(name = "numero_factura",nullable = false,unique = true,length = 50)
    @NotBlank(message = "El número de factura es obligatorio.")
    @Size(max = 50,message = "El número de factura no puede superar los 50 caracteres.")
    private String numeroFactura;

    @Column(name = "fecha_hora", nullable = false)
    @NotNull(message = "La fecha de la factura es obligatoria.")
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El subtotal es obligatorio.")
    @DecimalMin(value = "0.00",message = "El subtotal no puede ser negativo.")
    @Digits(integer = 10,fraction = 2,message = "El subtotal admite hasta 10 enteros y 2 decimales.")
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El impuesto es obligatorio.")
    @DecimalMin(value = "0.00",message = "El impuesto no puede ser negativo.")
    @Digits(integer = 10,fraction = 2,message = "El impuesto admite hasta 10 enteros y 2 decimales.")
    private BigDecimal impuesto;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El total es obligatorio.")
    @DecimalMin(value = "0.00",message = "El total no puede ser negativo.")
    @Digits(integer = 10,fraction = 2,message = "El total admite hasta 10 enteros y 2 decimales.")
    private BigDecimal total;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "El estado de la factura es obligatorio.")
    @Pattern(regexp = "EMITIDA|ANULADA",message = "El estado debe ser EMITIDA o ANULADA.")
    private String estado = "EMITIDA";
}