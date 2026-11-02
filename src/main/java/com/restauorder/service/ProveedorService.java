package com.restauorder.service;

import com.restauorder.domain.Empresa;
import com.restauorder.domain.Proveedor;
import com.restauorder.repository.EmpresaRepository;
import com.restauorder.repository.ProveedorRepository;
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
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final EmpresaRepository empresaRepository;
    private final Validator validator;

    // Obtener todos los proveedores o solamente los activos.
    @Transactional(readOnly = true)
    public List<Proveedor> getProveedores(boolean activo) {
        if (activo) {
            return proveedorRepository.findByActivoTrue();
        }

        return proveedorRepository.findAll();
    }

    // Obtener un proveedor por ID.
    @Transactional(readOnly = true)
    public Optional<Proveedor> getProveedor(Integer id) {
        validarId(id);
        return proveedorRepository.findById(id);
    }

    // Obtener proveedores de una empresa.
    @Transactional(readOnly = true)
    public List<Proveedor> getProveedoresPorEmpresa(Integer empresaId) {
        validarId(empresaId);

        return proveedorRepository.findByEmpresa_Id(empresaId);
    }

    // Obtener proveedores activos de una empresa.
    @Transactional(readOnly = true)
    public List<Proveedor> getProveedoresActivosPorEmpresa(
            Integer empresaId) {

        validarId(empresaId);

        return proveedorRepository.findByEmpresa_IdAndActivoTrue(
                empresaId
        );
    }

    // Registrar o modificar un proveedor.
    @Transactional
    public void save(Proveedor proveedor) {

        if (proveedor == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del proveedor."
            );
        }

        Proveedor proveedorGuardar;

        if (proveedor.getId() == null) {
            proveedorGuardar = new Proveedor();
        } else {
            validarId(proveedor.getId());

            proveedorGuardar = proveedorRepository
                    .findById(proveedor.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El proveedor que desea modificar no existe."
                    ));
        }

        if (proveedor.getEmpresa() == null
                || proveedor.getEmpresa().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una empresa para el proveedor."
            );
        }

        Integer empresaId = proveedor.getEmpresa().getId();
        validarId(empresaId);

        // Recuperar la empresa desde la base de datos.
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe."
                ));

        // Conservar la empresa para mantener la coherencia
        // con las compras anteriores del proveedor.
        if (proveedorGuardar.getId() != null
                && !Objects.equals(
                        proveedorGuardar.getEmpresa().getId(),
                        empresaId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la empresa "
                    + "de un proveedor existente."
            );
        }

        // Limpiar los textos recibidos.
        String nombre = limpiarTexto(proveedor.getNombre());
        String identificacion =
                limpiarTexto(proveedor.getIdentificacion());
        String telefono = limpiarTexto(proveedor.getTelefono());
        String correo = limpiarTexto(proveedor.getCorreo());
        String direccion = limpiarTexto(proveedor.getDireccion());

        // Validar antes de modificar el registro existente.
        Proveedor datos = new Proveedor();

        datos.setEmpresa(empresa);
        datos.setNombre(nombre);
        datos.setIdentificacion(identificacion);
        datos.setTelefono(telefono);
        datos.setCorreo(correo);
        datos.setDireccion(direccion);
        datos.setActivo(proveedor.isActivo());

        Set<ConstraintViolation<Proveedor>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Actualizar los datos sin reemplazar la lista de compras.
        proveedorGuardar.setEmpresa(empresa);
        proveedorGuardar.setNombre(nombre);
        proveedorGuardar.setIdentificacion(identificacion);
        proveedorGuardar.setTelefono(telefono);
        proveedorGuardar.setCorreo(correo);
        proveedorGuardar.setDireccion(direccion);
        proveedorGuardar.setActivo(proveedor.isActivo());

        try {
            proveedorRepository.saveAndFlush(proveedorGuardar);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar el proveedor. "
                    + "Verifique que los datos y la empresa sean válidos.",
                    e
            );
        }
    }

    // Eliminar un proveedor.
    @Transactional
    public void delete(Integer id) {

        validarId(id);

        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El proveedor con ID " + id + " no existe."
                ));

        try {
            proveedorRepository.delete(proveedor);
            proveedorRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el proveedor "
                    + "porque tiene compras asociadas. "
                    + "Puede desactivarlo en lugar de eliminarlo.",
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