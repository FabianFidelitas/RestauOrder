package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "Debe ingresar un correo válido.")
    @Size(max = 100,message = "El correo no puede superar los 100 caracteres.")
    private String correo;

    @Column(name = "contrasena", nullable = false, length = 255)
    @NotBlank(message = "La contraseña es obligatoria.")
    @Size(max = 255,message = "La contraseña almacenada no puede superar los 255 caracteres.")
    private String contrasena;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "El rol es obligatorio.")
    @Pattern(regexp = "ADMIN|MANTENIMIENTO|COCINA|MESERO|CAJERO|CLIENTE",message = "El rol del usuario no es válido.")
    private String rol;

    @Column(nullable = false)
    private boolean activo = true;
}