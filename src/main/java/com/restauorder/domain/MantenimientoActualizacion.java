package com.restauorder.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity(name = "MantenimientoActualizacion")
@Table(name = "mantenimiento_actualizacion")
public class MantenimientoActualizacion implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    /** Sucursal propietaria del registro. Es nullable para conservar registros históricos de empresa. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    @Column(nullable = false, length = 140)
    private String titulo;
    @Column(columnDefinition = "TEXT")
    private String descripcion;
    @Column(length = 40)
    private String version;
    @Column(nullable = false, length = 20)
    private String estado = "PLANIFICADA";
    @Column(name = "programada_para")
    private LocalDateTime programadaPara;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));

    @Column(name = "completada_por_id")
    private Integer completadaPorId;

    @Column(name = "fecha_finalizacion")
    private LocalDateTime fechaFinalizacion;

    @PreUpdate
    public void actualizarFecha() {
        fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
    }
}
