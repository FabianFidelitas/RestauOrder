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
@Table(name = "cliente")
public class Cliente implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "empresa_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.empresa}")
    private Empresa empresa;

    @Column(nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.nombre.del.cliente.es.obligatorio}")
    @Size(max = 100,message = "{validacion.el.nombre.no.puede.superar.los.100.caracteres}"
    )
    private String nombre;

    @Column(name = "primer_apellido", nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.primer.apellido.es.obligatorio}")
    @Size(max = 100,message = "{validacion.el.primer.apellido.no.puede.superar.los.100.caracteres}"
    )
    private String primerApellido;

    @Column(name = "segundo_apellido", nullable = false, length = 100)
    @NotBlank(message = "{validacion.el.segundo.apellido.es.obligatorio}")
    @Size(max = 100, message = "{validacion.el.segundo.apellido.no.puede.superar.los.100.caracteres}"
    )
    private String segundoApellido;

    @Column(length = 20)
    @Size(max = 20, message = "{validacion.el.telefono.no.puede.superar.los.20.caracteres}"
    )
    private String telefono;

    @Column(length = 100)
    @Email(message = "{validacion.debe.ingresar.un.correo.valido}")
    @Size(max = 100, message = "{validacion.el.correo.no.puede.superar.los.100.caracteres}"
    )
    private String correo;

    @Column(length = 30)
    @Size(max = 30, message = "{validacion.la.identificacion.no.puede.superar.los.30.caracteres}"
    )
    private String identificacion;

    @OneToOne(mappedBy = "cliente")
    private Usuario usuario;

    @OneToMany(mappedBy = "cliente")
    private List<Pedido> pedidos;
}
