package com.restauorder.service;

import com.restauorder.domain.Empresa;
import com.restauorder.repository.EmpresaRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final Validator validator;

    // Obtener todas las empresas o solamente las activas.
    @Transactional(readOnly = true)
    public List<Empresa> getEmpresas(boolean activa) {
        if (activa) {
            return empresaRepository.findByActivaTrue();
        }

        return empresaRepository.findAll();
    }

    // Obtener una empresa por ID.
    @Transactional(readOnly = true)
    public Optional<Empresa> getEmpresa(Integer id) {
        validarId(id);
        return empresaRepository.findById(id);
    }

    // Registrar o modificar una empresa.
    @Transactional
    public void save(Empresa empresa) {

        if (empresa == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos de la empresa."
            );
        }

        Empresa empresaGuardar;

        if (empresa.getId() == null) {
            empresaGuardar = new Empresa();
        } else {
            validarId(empresa.getId());

            empresaGuardar = empresaRepository
                    .findById(empresa.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La empresa que desea modificar no existe."
                    ));
        }

        // Limpiar los textos recibidos.
        String descripcion = limpiarTexto(empresa.getDescripcion());
        String nombreEmpresa = limpiarTexto(empresa.getNombreEmpresa());
        String cedulaJuridica = limpiarTexto(empresa.getCedulaJuridica());
        String correo = limpiarTexto(empresa.getCorreo());
        String telefono = limpiarTexto(empresa.getTelefono());
        String moneda = limpiarTexto(empresa.getMoneda());

        if (moneda != null) {
            moneda = moneda.toUpperCase(Locale.ROOT);
        }

        // Validar los datos antes de modificar el registro existente.
        Empresa datos = new Empresa();

        datos.setDescripcion(descripcion);
        datos.setNombreEmpresa(nombreEmpresa);
        datos.setCedulaJuridica(cedulaJuridica);
        datos.setCorreo(correo);
        datos.setTelefono(telefono);
        datos.setMoneda(moneda);
        datos.setActiva(empresa.isActiva());

        Set<ConstraintViolation<Empresa>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Actualizar únicamente los campos permitidos.
        // Se conservan las relaciones existentes.
        empresaGuardar.setDescripcion(descripcion);
        empresaGuardar.setNombreEmpresa(nombreEmpresa);
        empresaGuardar.setCedulaJuridica(cedulaJuridica);
        empresaGuardar.setCorreo(correo);
        empresaGuardar.setTelefono(telefono);
        empresaGuardar.setMoneda(moneda);
        empresaGuardar.setActiva(empresa.isActiva());

        try {
            empresaRepository.saveAndFlush(empresaGuardar);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar la empresa. "
                    + "Verifique que la cédula jurídica no esté registrada "
                    + "en otra empresa y que los datos sean válidos.",
                    e
            );
        }
    }

    // Eliminar una empresa.
    @Transactional
    public void delete(Integer id) {

        validarId(id);

        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa con ID " + id + " no existe."
                ));

        try {
            empresaRepository.delete(empresa);
            empresaRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar la empresa porque tiene "
                    + "sucursales, clientes, categorías, productos "
                    + "o proveedores asociados.",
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