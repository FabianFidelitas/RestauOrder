package com.restauorder.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.time.ZoneId;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity(name = "MantenimientoTarea")
@Table(name = "mantenimiento_tarea")
public class MantenimientoTarea implements Serializable {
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

    @Column(nullable = false, length = 160)
    private String titulo;
    @Column(columnDefinition = "TEXT")
    private String descripcion;
    @Column(nullable = false, length = 12)
    private String prioridad = "MEDIA";
    @Column(length = 100)
    private String responsable;
    @ManyToOne
    @JoinColumn(name = "responsable_id")
    private Empleado empleadoResponsable;

    @Column(nullable = false, length = 10)
    private String frecuencia = "UNICA";

    public LocalDate periodo(LocalDate dia) {
        return switch (frecuencia) {
            case "SEMANAL" -> dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "MENSUAL" -> dia.withDayOfMonth(1);
            default -> fechaCreacion.toLocalDate();
        };
    }

    public LocalDate getPeriodoActual() {
        return periodo(LocalDate.now(ZoneId.of("America/Costa_Rica")));
    }

    public boolean isCompletada() {
        return completada && ("UNICA".equals(frecuencia) || (fechaFinalizacion != null
                && periodo(fechaFinalizacion.toLocalDate()).equals(getPeriodoActual())));
    }

    @Column(nullable = false)
    private boolean completada = false;
    @Column(name = "fecha_finalizacion")
    private LocalDateTime fechaFinalizacion;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));

    @PreUpdate
    public void actualizarFecha() {
        fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
    }
}
