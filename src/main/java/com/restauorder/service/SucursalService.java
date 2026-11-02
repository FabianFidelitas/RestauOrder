package com.restauorder.service;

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

    // Obtener todas las sucursales o solamente las activas.
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursales(boolean activa) {
        if (activa) {
            return sucursalRepository.findByActivaTrue();
        }

        return sucursalRepository.findAll();
    }

    // Obtener una sucursal por ID.
    @Transactional(readOnly = true)
    public Optional<Sucursal> getSucursal(Integer id) {
        validarId(id);
        return sucursalRepository.findById(id);
    }

    // Obtener sucursales de una empresa.
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursalesPorEmpresa(Integer empresaId) {
        validarId(empresaId);

        return sucursalRepository.findByEmpresa_Id(empresaId);
    }

    // Obtener sucursales activas de una empresa.
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursalesActivasPorEmpresa(
            Integer empresaId) {

        validarId(empresaId);

        return sucursalRepository.findByEmpresa_IdAndActivaTrue(
                empresaId
        );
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

        if (sucursal.getId() == null) {
            sucursalGuardar = new Sucursal();
        } else {
            validarId(sucursal.getId());

            sucursalGuardar = sucursalRepository
                    .buscarParaActualizar(sucursal.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La sucursal que desea modificar no existe."
                    ));
        }

        if (sucursal.getEmpresa() == null
                || sucursal.getEmpresa().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una empresa para la sucursal."
            );
        }

        Integer empresaId = sucursal.getEmpresa().getId();
        validarId(empresaId);

        // Recuperar la empresa desde la base de datos.
        Empresa empresa = empresaRepository.findById(empresaId)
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
        datos.setActiva(sucursal.isActiva());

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
        sucursalGuardar.setActiva(sucursal.isActiva());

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

        Sucursal sucursal = sucursalRepository
                .buscarParaActualizar(id)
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

    // Validar identificadores.
    private void validarId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un ID válido."
            );
        }
    }

    // Quitar espacios externos y convertir textos vacíos en null.
    private String limpiarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }

        return texto.trim();
    }
}