package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;
import static com.restauorder.service.Validaciones.limpiarTexto;

import com.restauorder.domain.Empresa;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.EmpresaRepository;
import com.restauorder.repository.SucursalRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SucursalService {

    private final SucursalRepository sucursalRepository;
    private final EmpresaRepository empresaRepository;
    private final Validator validator;
    private final EmpresaService empresaContext;

    // Obtener todas las sucursales o solamente las activas.
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursales(boolean activa) {
        Integer empresaId = empresaContext.getEmpresaIdActual();
        if (empresaContext.esGerente()) {
            Integer sucursalActual = empresaContext.getSucursalGerenteActualId();
            return sucursalRepository.findByIdAndEmpresa_Id(sucursalActual, empresaId)
                    .filter(s -> !activa || s.isActiva()).map(List::of).orElseGet(List::of);
        }
        return activa ? sucursalRepository.findByEmpresa_IdAndActivaTrue(empresaId)
                : sucursalRepository.findByEmpresa_Id(empresaId);
    }

    public Sucursal seleccionarActiva(List<Sucursal> activas, Integer sucursalId) {
        for (Sucursal sucursal : activas) {
            if (sucursal.getId().equals(sucursalId)) {
                return sucursal;
            }
        }
        return activas.isEmpty() ? null : activas.get(0);
    }

    // Obtener una sucursal por ID.
    @Transactional(readOnly = true)
    public Optional<Sucursal> getSucursal(Integer id) {
        validarId(id);
        empresaContext.validarSucursalGerente(id);
        return sucursalRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual());
    }

    // Obtener sucursales de una empresa.
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursalesPorEmpresa(Integer empresaId) {
        validarId(empresaId);

        empresaContext.validarEmpresa(empresaId);
        if (empresaContext.esGerente()) {
            return sucursalRepository.findByIdAndEmpresa_Id(empresaContext.getSucursalGerenteActualId(), empresaId)
                    .map(List::of).orElseGet(List::of);
        }
        return sucursalRepository.findByEmpresa_Id(empresaId);
    }

    // Obtener sucursales activas de una empresa.
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursalesActivasPorEmpresa(
            Integer empresaId) {

        validarId(empresaId);

        empresaContext.validarEmpresa(empresaId);
        if (empresaContext.esGerente()) {
            return sucursalRepository.findByIdAndEmpresa_Id(empresaContext.getSucursalGerenteActualId(), empresaId)
                    .filter(Sucursal::isActiva).map(List::of).orElseGet(List::of);
        }
        return sucursalRepository.findByEmpresa_IdAndActivaTrue(empresaId);
    }

    // Registrar o modificar una sucursal.
    @Transactional
    public void save(Sucursal sucursal) {

        if (sucursal == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos de la sucursal."
            );
        }

        Sucursal sucursalGuardar;

        if (empresaContext.esGerente() && sucursal.getId() == null) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Un gerente puede administrar la sucursal seleccionada, pero no crear sucursales nuevas.");
        }

        if (sucursal.getId() == null) {
            sucursalGuardar = new Sucursal();
        } else {
            validarId(sucursal.getId());
            empresaContext.validarSucursalGerente(sucursal.getId());

            sucursalGuardar = sucursalRepository
                    .findByIdAndEmpresa_Id(sucursal.getId(), empresaContext.getEmpresaIdActual())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La sucursal que desea modificar no existe."
                    ));
        }

        Integer empresaId = empresaContext.getEmpresaIdActual();
        validarId(empresaId);

        // Recuperar la empresa desde la base de datos.
        Empresa empresa = empresaRepository.findByIdAndActivaTrue(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe."
                ));

        // Conservar la empresa para mantener la coherencia
        // con inventarios, empleados, compras y pedidos.
        if (sucursalGuardar.getId() != null
                && !Objects.equals(
                        sucursalGuardar.getEmpresa().getId(),
                        empresaId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la empresa "
                    + "de una sucursal existente."
            );
        }

        String nombre = limpiarTexto(sucursal.getNombre());
        String direccion = limpiarTexto(sucursal.getDireccion());
        String telefono = limpiarTexto(sucursal.getTelefono());

        // Validar antes de modificar el registro existente.
        Sucursal datos = new Sucursal();

        datos.setEmpresa(empresa);
        datos.setNombre(nombre);
        datos.setDireccion(direccion);
        datos.setTelefono(telefono);
        datos.setHoraApertura(sucursal.getHoraApertura());
        datos.setHoraCierre(sucursal.getHoraCierre());
        // El gerente no puede activar ni desactivar sucursales. Como el formulario
        // de gerente no envía ese campo, se conserva el valor persistido.
        boolean activaFinal = empresaContext.esGerente()
                ? sucursalGuardar.isActiva()
                : sucursal.isActiva();
        datos.setActiva(activaFinal);

        Set<ConstraintViolation<Sucursal>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Actualizar solamente los campos permitidos.
        // Se conservan todas las relaciones existentes.
        sucursalGuardar.setEmpresa(empresa);
        sucursalGuardar.setNombre(nombre);
        sucursalGuardar.setDireccion(direccion);
        sucursalGuardar.setTelefono(telefono);
        sucursalGuardar.setHoraApertura(sucursal.getHoraApertura());
        sucursalGuardar.setHoraCierre(sucursal.getHoraCierre());
        sucursalGuardar.setActiva(activaFinal);

        try {
            sucursalRepository.saveAndFlush(sucursalGuardar);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar la sucursal. "
                    + "Verifique que los datos y la empresa sean válidos.",
                    e
            );
        }
    }

    // Eliminar una sucursal.
    @Transactional
    public void delete(Integer id) {

        validarId(id);
        if (empresaContext.esGerente()) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Un gerente no puede eliminar sucursales.");
        }

        Sucursal sucursal = sucursalRepository
                .findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La sucursal con ID " + id + " no existe."
                ));

        try {
            sucursalRepository.delete(sucursal);
            sucursalRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar la sucursal porque tiene "
                    + "empleados, mesas, inventarios, compras "
                    + "o pedidos asociados. "
                    + "Puede desactivarla en lugar de eliminarla.",
                    e
            );
        }
    }
}
