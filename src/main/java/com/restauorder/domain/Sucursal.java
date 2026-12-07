package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "sucursal")
public class Sucursal implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "empresa_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.empresa}")
    private Empresa empresa;

    @Column(nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.nombre.de.la.sucursal.es.obligatorio}")
    @Size(max = 100,message = "{validacion.el.nombre.no.puede.superar.los.100.caracteres}")
    private String nombre;

    @Column(nullable = false, length = 255)
    @NotBlank(message = "{validacion.la.direccion.es.obligatoria}")
    @Size(max = 255,message = "{validacion.la.direccion.no.puede.superar.los.255.caracteres}")
    private String direccion;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "{validacion.el.telefono.es.obligatorio}")
    @Size(max = 20,message = "{validacion.el.telefono.no.puede.superar.los.20.caracteres}")
    private String telefono;

    @Column(name = "hora_apertura", nullable = false)
    @NotNull(message = "{validacion.debe.indicar.la.hora.de.apertura}")
    private LocalTime horaApertura;

    @Column(name = "hora_cierre", nullable = false)
    @NotNull(message = "{validacion.debe.indicar.la.hora.de.cierre}")
    private LocalTime horaCierre;

    @Column(nullable = false)
    private boolean activa = true;

    @OneToMany(mappedBy = "sucursal")
    private List<Empleado> empleados;

    @OneToMany(mappedBy = "sucursal")
    private List<Mesa> mesas;

    @OneToMany(mappedBy = "sucursal")
    private List<Inventario> inventarios;

    @OneToMany(mappedBy = "sucursal")
    private List<Compra> compras;

    @OneToMany(mappedBy = "sucursal")
    private List<Pedido> pedidos;
}