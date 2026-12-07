package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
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
@Table(name = "pedido")
public class Pedido implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "sucursal_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.sucursal}")
    private Sucursal sucursal;

    @ManyToOne
    @JoinColumn(name = "mesa_id")
    private Mesa mesa;

    @ManyToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne
    @JoinColumn(name = "empleado_id", nullable = false)
    @NotNull(message = "{validacion.debe.indicar.el.empleado.responsable}")
    private Empleado empleado;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "{validacion.debe.seleccionar.el.tipo.de.pedido}")
    @Pattern(regexp = "SALON|LLEVAR|DOMICILIO",message = "{validacion.el.tipo.debe.ser.salon.llevar.o.domicilio}")
    private String tipo = "SALON";

    @Column(nullable = false, length = 20)
    @NotBlank(message = "{validacion.el.estado.del.pedido.es.obligatorio}")
    @Pattern(regexp = "PENDIENTE|EN_PREPARACION|LISTO|ENTREGADO|PAGADO|CANCELADO",message = "{validacion.el.estado.del.pedido.no.es.valido}")
    private String estado = "PENDIENTE";

    @Column(name = "fecha_hora", nullable = false)
    @NotNull(message = "{validacion.la.fecha.del.pedido.es.obligatoria}")
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "{validacion.el.subtotal.es.obligatorio}")
    @DecimalMin(value = "0.00",message = "{validacion.el.subtotal.no.puede.ser.negativo}")
    @Digits(integer = 10,fraction = 2,message = "{validacion.el.subtotal.admite.hasta.10.enteros.y.2.decimales}")
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "{validacion.el.impuesto.es.obligatorio}")
    @DecimalMin(value = "0.00",message = "{validacion.el.impuesto.no.puede.ser.negativo}")
    @Digits(integer = 10,fraction = 2,message = "{validacion.el.impuesto.admite.hasta.10.enteros.y.2.decimales}")
    private BigDecimal impuesto = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "{validacion.el.total.es.obligatorio}")
    @DecimalMin(value = "0.00",message = "{validacion.el.total.no.puede.ser.negativo}")
    @Digits(integer = 10,fraction = 2,message = "{validacion.el.total.admite.hasta.10.enteros.y.2.decimales}")
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "inventario_descontado", nullable = false)
    private boolean inventarioDescontado = false;

    @OneToMany(mappedBy = "pedido")
    private List<DetallePedido> detalles;

    @OneToMany(mappedBy = "pedido")
    private List<MovimientoInventario> movimientos;

    @OneToMany(mappedBy = "pedido")
    private List<Pago> pagos;

    @OneToOne(mappedBy = "pedido")
    private Factura factura;

    public String getNombreCliente() {
        if (cliente == null) return "Sin cliente asociado";
        return String.join(" ", cliente.getNombre(), cliente.getPrimerApellido(), cliente.getSegundoApellido());
    }
}