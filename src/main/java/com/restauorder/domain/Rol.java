package com.restauorder.domain;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;

@Entity
@Getter
public class Rol {
    private static final Set<String> ROLES_EMPLEADO = Set.of(
            "ADMIN", "GERENTE", "MANTENIMIENTO", "COCINA", "MESERO", "CAJERO");

    public static boolean esDeEmpleado(String codigo) {
        return codigo != null && ROLES_EMPLEADO.contains(codigo);
    }

    @Id
    @Column(length = 20)
    private String codigo;

    @ManyToMany
    @JoinTable(name = "rol_permiso",
            joinColumns = @JoinColumn(name = "rol"),
            inverseJoinColumns = @JoinColumn(name = "permiso"))
    private Set<Permiso> permisos = new HashSet<>();
}
