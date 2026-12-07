package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "proveedor")
public class Proveedor implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "empresa_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.empresa}")
    private Empresa empresa;

    @Column(nullable = false, length = 120)
    @NotBlank(message = "{validacion.el.nombre.del.proveedor.es.obligatorio}")
    @Size(max = 120,message = "{validacion.el.nombre.no.puede.superar.los.120.caracteres}")
    private String nombre;

    @Column(length = 30)
    @Size(max = 30,message = "{validacion.la.identificacion.no.puede.superar.los.30.caracteres}")
    private String identificacion;

    @Column(length = 20)
    @Size(max = 20,message = "{validacion.el.telefono.no.puede.superar.los.20.caracteres}")
    private String telefono;

    @Column(length = 100)
    @Email(message = "{validacion.debe.ingresar.un.correo.valido}")
    @Size(max = 100,message = "{validacion.el.correo.no.puede.superar.los.100.caracteres}")
    private String correo;

    @Column(length = 255)
    @Size(max = 255,message = "{validacion.la.direccion.no.puede.superar.los.255.caracteres}")
    private String direccion;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "proveedor")
    private List<Compra> compras;
}