package com.restauorder.repository;

import com.restauorder.domain.Mantenimiento.MantenimientoActualizacion;
import com.restauorder.domain.Mantenimiento.MantenimientoIncidencia;
import com.restauorder.domain.Mantenimiento.MantenimientoTarea;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MantenimientoRepository {

    @PersistenceContext
    private EntityManager entityManager;

    // INCIDENCIAS
    public List<MantenimientoIncidencia> listarIncidencias() {
        return entityManager.createQuery(
                "SELECT i FROM MantenimientoIncidencia i ORDER BY i.fechaCreacion DESC",
                MantenimientoIncidencia.class).getResultList();
    }

    public Optional<MantenimientoIncidencia> buscarIncidencia(Integer id) {
        return Optional.ofNullable(entityManager.find(MantenimientoIncidencia.class, id));
    }

    public void guardarIncidencia(MantenimientoIncidencia incidencia) {
        if (incidencia.getId() == null) {
            entityManager.persist(incidencia);
        } else {
            entityManager.merge(incidencia);
        }
    }

    // TAREAS
    public List<MantenimientoTarea> listarTareas() {
        return entityManager.createQuery(
                "SELECT t FROM MantenimientoTarea t ORDER BY t.fechaCreacion DESC",
                MantenimientoTarea.class).getResultList();
    }

    public Optional<MantenimientoTarea> buscarTarea(Integer id) {
        return Optional.ofNullable(entityManager.find(MantenimientoTarea.class, id));
    }

    public void guardarTarea(MantenimientoTarea tarea) {
        if (tarea.getId() == null) {
            entityManager.persist(tarea);
        } else {
            entityManager.merge(tarea);
        }
    }

    // ACTUALIZACIONES
    public List<MantenimientoActualizacion> listarActualizaciones() {
        return entityManager.createQuery(
                "SELECT a FROM MantenimientoActualizacion a ORDER BY a.fechaCreacion DESC",
                MantenimientoActualizacion.class).getResultList();
    }

    public Optional<MantenimientoActualizacion> buscarActualizacion(Integer id) {
        return Optional.ofNullable(entityManager.find(MantenimientoActualizacion.class, id));
    }

    public void guardarActualizacion(MantenimientoActualizacion actualizacion) {
        if (actualizacion.getId() == null) {
            entityManager.persist(actualizacion);
        } else {
            entityManager.merge(actualizacion);
        }
    }
}
