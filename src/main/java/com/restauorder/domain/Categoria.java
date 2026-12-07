package com.restauorder.domain;

import jakarta.persistence.*;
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
@Table(name = "categoria")
public class Categoria implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @org.hibernate.annotations.Formula("(imagen IS NOT NULL)")
    private boolean tieneImagen;

    @ManyToOne
    @JoinColumn(name = "empresa_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.empresa}")
    private Empresa empresa;

    @Column(nullable = false, length = 50)
    @NotBlank(message = "{validacion.el.nombre.de.la.categoria.es.obligatorio}")
    @Size(max = 50,message = "{validacion.el.nombre.no.puede.superar.los.50.caracteres}"
    )
    private String nombre;

    @Column(length = 255)
    @Size(max = 255,message = "{validacion.la.descripcion.no.puede.superar.los.255.caracteres}"
    )
    private String descripcion;

    @OneToMany(mappedBy = "categoria")
    private List<Producto> productos;
}