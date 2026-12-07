package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "usuario")
public class Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "empleado_id", unique = true)
    private Empleado empleado;

    @OneToOne
    @JoinColumn(name = "cliente_id", unique = true)
    private Cliente cliente;

    @Column(nullable = false, unique = true, length = 100)
    @NotBlank(message = "{validacion.el.correo.es.obligatorio}")
    @Email(message = "{validacion.debe.ingresar.un.correo.valido}")
    @Size(max = 100,message = "{validacion.el.correo.no.puede.superar.los.100.caracteres}")
    private String correo;

    @Column(name = "contrasena", nullable = false, length = 255)
    @NotBlank(message = "{validacion.la.contrasena.es.obligatoria}")
    @Size(max = 255,message = "{validacion.la.contrasena.almacenada.no.puede.superar.los.255.caracteres}")
    private String contrasena;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rol", referencedColumnName = "codigo", nullable = false)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;
}