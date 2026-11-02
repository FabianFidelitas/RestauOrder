package com.restauorder.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public final class Mantenimiento {

    private Mantenimiento() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Entity(name = "MantenimientoIncidencia")
    @Table(name = "mantenimiento_incidencia")
    public static class MantenimientoIncidencia implements Serializable {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Integer id;

        @Column(nullable = false, length = 140)
        private String titulo;
        @Column(columnDefinition = "TEXT")
        private String descripcion;
        @Column(nullable = false, length = 12)
        private String severidad = "MEDIA";
        @Column(nullable = false, length = 20)
        private String estado = "ABIERTA";

        @Column(name = "fecha_creacion", nullable = false)
        private LocalDateTime fechaCreacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        @Column(name = "fecha_actualizacion", nullable = false)
        private LocalDateTime fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));

        @PreUpdate
        public void actualizarFecha() {
            fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Entity(name = "MantenimientoTarea")
    @Table(name = "mantenimiento_tarea")
    public static class MantenimientoTarea implements Serializable {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Integer id;

        @Column(nullable = false, length = 160)
        private String titulo;
        @Column(columnDefinition = "TEXT")
        private String descripcion;
        @Column(nullable = false, length = 12)
        private String prioridad = "MEDIA";
        @Column(length = 100)
        private String responsable;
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

    @Getter
    @Setter
    @NoArgsConstructor
    @Entity(name = "MantenimientoActualizacion")
    @Table(name = "mantenimiento_actualizacion")
    public static class MantenimientoActualizacion implements Serializable {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Integer id;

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

        @PreUpdate
        public void actualizarFecha() {
            fechaActualizacion = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        }
    }
}
