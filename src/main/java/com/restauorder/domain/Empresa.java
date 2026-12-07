package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "empresa")
public class Empresa implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 150)
    @NotBlank(message = "{validacion.la.descripcion.es.obligatoria}")
    @Size(max = 150,message = "{validacion.la.descripcion.no.puede.superar.los.150.caracteres}")
    private String descripcion;

    @Column(name = "nombre_empresa", nullable = false, length = 150)
    @NotBlank(message = "{validacion.el.nombre.de.la.empresa.es.obligatorio}")
    @Size(max = 150,message = "{validacion.el.nombre.no.puede.superar.los.150.caracteres}")
    private String nombreEmpresa;

    @Column(name = "cedula_juridica",nullable = false,unique = true,length = 20)
    @NotBlank(message = "{validacion.la.cedula.juridica.es.obligatoria}")
    @Size(max = 20,message = "{validacion.la.cedula.juridica.no.puede.superar.los.20.caracteres}")
    private String cedulaJuridica;

    @Column(nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.correo.es.obligatorio}")
    @Email(message = "{validacion.debe.ingresar.un.correo.valido}")
    @Size(max = 100,message = "{validacion.el.correo.no.puede.superar.los.100.caracteres}")
    private String correo;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "{validacion.el.telefono.es.obligatorio}")
    @Size(max = 20,message = "{validacion.el.telefono.no.puede.superar.los.20.caracteres}")
    private String telefono;

    @Column(nullable = false, length = 3)
    @NotBlank(message = "{validacion.la.moneda.es.obligatoria}")
    @Size(min = 3,max = 3,message = "{validacion.el.codigo.de.moneda.debe.tener.3.caracteres}")
    private String moneda = "CRC";

    @Column(nullable = false)
    private boolean activa = true;

    @OneToMany(mappedBy = "empresa")
    private List<Sucursal> sucursales;

    @OneToMany(mappedBy = "empresa")
    private List<Cliente> clientes;

    @OneToMany(mappedBy = "empresa")
    private List<Categoria> categorias;

    @OneToMany(mappedBy = "empresa")
    private List<Producto> productos;

    @OneToMany(mappedBy = "empresa")
    private List<Proveedor> proveedores;
}
