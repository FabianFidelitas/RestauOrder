package com.restauorder.repository;

import com.restauorder.domain.MantenimientoActualizacion;
import com.restauorder.domain.MantenimientoIncidencia;
import com.restauorder.domain.MantenimientoTarea;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MantenimientoRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<MantenimientoIncidencia> listarIncidencias(Integer empresaId) {
        return entityManager.createQuery(
                "SELECT i FROM MantenimientoIncidencia i WHERE i.empresa.id = :empresaId ORDER BY i.fechaCreacion DESC",
                MantenimientoIncidencia.class).setParameter("empresaId", empresaId).getResultList();
    }

    public List<MantenimientoIncidencia> listarIncidenciasPorSucursal(Integer empresaId, Integer sucursalId) {
        return entityManager.createQuery(
                "SELECT i FROM MantenimientoIncidencia i WHERE i.empresa.id = :empresaId AND i.sucursal.id = :sucursalId ORDER BY i.fechaCreacion DESC",
                MantenimientoIncidencia.class).setParameter("empresaId", empresaId)
                .setParameter("sucursalId", sucursalId).getResultList();
    }

    public Optional<MantenimientoIncidencia> buscarIncidencia(Integer id, Integer empresaId) {
        return entityManager.createQuery(
                "SELECT i FROM MantenimientoIncidencia i WHERE i.id = :id AND i.empresa.id = :empresaId",
                MantenimientoIncidencia.class).setParameter("id", id).setParameter("empresaId", empresaId)
                .getResultStream().findFirst();
    }

    public Optional<MantenimientoIncidencia> buscarIncidenciaPorSucursal(Integer id, Integer empresaId, Integer sucursalId) {
        return entityManager.createQuery(
                "SELECT i FROM MantenimientoIncidencia i WHERE i.id = :id AND i.empresa.id = :empresaId AND i.sucursal.id = :sucursalId",
                MantenimientoIncidencia.class).setParameter("id", id).setParameter("empresaId", empresaId)
                .setParameter("sucursalId", sucursalId).getResultStream().findFirst();
    }

    public void guardarIncidencia(MantenimientoIncidencia incidencia) {
        if (incidencia.getId() == null) entityManager.persist(incidencia);
        else entityManager.merge(incidencia);
    }

    public List<MantenimientoTarea> listarTareas(Integer empresaId) {
        return entityManager.createQuery(
                "SELECT t FROM MantenimientoTarea t WHERE t.empresa.id = :empresaId ORDER BY t.fechaCreacion DESC",
                MantenimientoTarea.class).setParameter("empresaId", empresaId).getResultList();
    }

    public List<MantenimientoTarea> listarTareasPorSucursal(Integer empresaId, Integer sucursalId) {
        return entityManager.createQuery(
                "SELECT t FROM MantenimientoTarea t WHERE t.empresa.id = :empresaId AND t.sucursal.id = :sucursalId ORDER BY t.fechaCreacion DESC",
                MantenimientoTarea.class).setParameter("empresaId", empresaId)
                .setParameter("sucursalId", sucursalId).getResultList();
    }

    public Optional<MantenimientoTarea> buscarTarea(Integer id, Integer empresaId) {
        return entityManager.createQuery(
                "SELECT t FROM MantenimientoTarea t WHERE t.id = :id AND t.empresa.id = :empresaId",
                MantenimientoTarea.class).setParameter("id", id).setParameter("empresaId", empresaId)
                .setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst();
    }

    public Optional<MantenimientoTarea> buscarTareaPorSucursal(Integer id, Integer empresaId, Integer sucursalId) {
        return entityManager.createQuery(
                "SELECT t FROM MantenimientoTarea t WHERE t.id = :id AND t.empresa.id = :empresaId AND t.sucursal.id = :sucursalId",
                MantenimientoTarea.class).setParameter("id", id).setParameter("empresaId", empresaId)
                .setParameter("sucursalId", sucursalId).setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst();
    }

    public void guardarTarea(MantenimientoTarea tarea) {
        if (tarea.getId() == null) entityManager.persist(tarea);
        else entityManager.merge(tarea);
    }

    public List<MantenimientoActualizacion> listarActualizaciones(Integer empresaId) {
        return entityManager.createQuery(
                "SELECT a FROM MantenimientoActualizacion a WHERE a.empresa.id = :empresaId ORDER BY a.fechaCreacion DESC",
                MantenimientoActualizacion.class).setParameter("empresaId", empresaId).getResultList();
    }

    public List<MantenimientoActualizacion> listarActualizacionesPorSucursal(Integer empresaId, Integer sucursalId) {
        return entityManager.createQuery(
                "SELECT a FROM MantenimientoActualizacion a WHERE a.empresa.id = :empresaId AND a.sucursal.id = :sucursalId ORDER BY a.fechaCreacion DESC",
                MantenimientoActualizacion.class).setParameter("empresaId", empresaId)
                .setParameter("sucursalId", sucursalId).getResultList();
    }

    public Optional<MantenimientoActualizacion> buscarActualizacion(Integer id, Integer empresaId) {
        return entityManager.createQuery(
                "SELECT a FROM MantenimientoActualizacion a WHERE a.id = :id AND a.empresa.id = :empresaId",
                MantenimientoActualizacion.class).setParameter("id", id).setParameter("empresaId", empresaId)
                .getResultStream().findFirst();
    }

    public Optional<MantenimientoActualizacion> buscarActualizacionPorSucursal(Integer id, Integer empresaId, Integer sucursalId) {
        return entityManager.createQuery(
                "SELECT a FROM MantenimientoActualizacion a WHERE a.id = :id AND a.empresa.id = :empresaId AND a.sucursal.id = :sucursalId",
                MantenimientoActualizacion.class).setParameter("id", id).setParameter("empresaId", empresaId)
                .setParameter("sucursalId", sucursalId).getResultStream().findFirst();
    }

    public void guardarActualizacion(MantenimientoActualizacion actualizacion) {
        if (actualizacion.getId() == null) entityManager.persist(actualizacion);
        else entityManager.merge(actualizacion);
    }
}
