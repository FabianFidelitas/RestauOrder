package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "empleado")
public class Empleado implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "sucursal_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.sucursal}")
    private Sucursal sucursal;

    @Column(nullable = false, length = 60)
    @NotBlank(message = "{validacion.el.nombre.del.empleado.es.obligatorio}")
    @Size(max = 60,message = "{validacion.el.nombre.no.puede.superar.los.60.caracteres}")
    private String nombre;

    @Column(name = "primer_apellido", nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.primer.apellido.es.obligatorio}")
    @Size(max = 100,message = "{validacion.el.primer.apellido.no.puede.superar.los.100.caracteres}")
    private String primerApellido;

    @Column(name = "segundo_apellido", nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.segundo.apellido.es.obligatorio}")
    @Size(max = 100,message = "{validacion.el.segundo.apellido.no.puede.superar.los.100.caracteres}"
    )
    private String segundoApellido;

    @Column(nullable = false, length = 30)
    @NotBlank(message = "{validacion.la.identificacion.es.obligatoria}")
    @Size(max = 30,message = "{validacion.la.identificacion.no.puede.superar.los.30.caracteres}")
    private String identificacion;

    @Column(nullable = false, unique = true, length = 100)
    @NotBlank(message = "{validacion.el.correo.es.obligatorio}")
    @Email(message = "{validacion.debe.ingresar.un.correo.valido}")
    @Size(max = 100,message = "{validacion.el.correo.no.puede.superar.los.100.caracteres}")
    private String correo;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "{validacion.debe.seleccionar.un.rol}")
    @Pattern(regexp = "ADMIN|GERENTE|MANTENIMIENTO|COCINA|MESERO|CAJERO",message = "{validacion.el.rol.del.empleado.no.es.valido}")
    private String rol = "MESERO";

    @Column(name = "fecha_ingreso", nullable = false)
    @NotNull(message = "{validacion.la.fecha.de.ingreso.es.obligatoria}")
    private LocalDate fechaIngreso = LocalDate.now();

    @Column(nullable = false)
    private boolean activo = true;

    @OneToOne(mappedBy = "empleado")
    private Usuario usuario;

    @OneToMany(mappedBy = "empleado")
    private List<Compra> compras;

    @OneToMany(mappedBy = "empleado")
    private List<Pedido> pedidos;

    @OneToMany(mappedBy = "empleado")
    private List<MovimientoInventario> movimientos;
}