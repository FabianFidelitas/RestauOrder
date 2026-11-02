package com.restauorder.service;

import com.restauorder.domain.Empleado;
import com.restauorder.domain.Sucursal;
import com.restauorder.domain.Usuario;
import com.restauorder.repository.EmpleadoRepository;
import com.restauorder.repository.SucursalRepository;
import com.restauorder.repository.UsuarioRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final SucursalRepository sucursalRepository;
    private final UsuarioRepository usuarioRepository;
    private final Validator validator;

    // Obtener todos los empleados o solamente los activos.
    @Transactional(readOnly = true)
    public List<Empleado> getEmpleados(boolean activo) {
        if (activo) {
            return empleadoRepository.findByActivoTrue();
        }

        return empleadoRepository.findAll();
    }

    // Obtener un empleado por ID.
    @Transactional(readOnly = true)
    public Optional<Empleado> getEmpleado(Integer id) {
        validarId(id);
        return empleadoRepository.findById(id);
    }

    // Obtener empleados de una sucursal.
    @Transactional(readOnly = true)
    public List<Empleado> getEmpleadosPorSucursal(Integer sucursalId) {
        validarId(sucursalId);
        return empleadoRepository.findBySucursal_Id(sucursalId);
    }

    // Obtener empleados activos de una sucursal.
    @Transactional(readOnly = true)
    public List<Empleado> getEmpleadosActivosPorSucursal(
            Integer sucursalId) {

        validarId(sucursalId);

        return empleadoRepository.findBySucursal_IdAndActivoTrue(
                sucursalId
        );
    }

    // Obtener empleados por rol.
    @Transactional(readOnly = true)
    public List<Empleado> getEmpleadosPorRol(String rol) {
        validarRol(rol);
        return empleadoRepository.findByRol(rol);
    }

    // Obtener empleados por sucursal y rol.
    @Transactional(readOnly = true)
    public List<Empleado> getEmpleadosPorSucursalYRol(
            Integer sucursalId,
            String rol) {

        validarId(sucursalId);
        validarRol(rol);

        return empleadoRepository.findBySucursal_IdAndRol(
                sucursalId,
                rol
        );
    }

    // Registrar o modificar un empleado.
    @Transactional
    public void save(Empleado empleado) {

        if (empleado == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del empleado."
            );
        }

        Empleado empleadoGuardar;

        if (empleado.getId() == null) {
            empleadoGuardar = new Empleado();
        } else {
            validarId(empleado.getId());

            empleadoGuardar = empleadoRepository
                    .findById(empleado.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El empleado que desea modificar no existe."
                    ));
        }

        // Validar la sucursal seleccionada.
        if (empleado.getSucursal() == null
                || empleado.getSucursal().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal para el empleado."
            );
        }

        Integer sucursalId = empleado.getSucursal().getId();

        Sucursal sucursal = sucursalRepository.findById(sucursalId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La sucursal seleccionada no existe."
                ));

        // Mantener la sucursal para conservar la coherencia
        // con compras, pedidos y movimientos anteriores.
        if (empleadoGuardar.getId() != null
                && !empleadoGuardar.getSucursal().getId()
                        .equals(sucursalId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la sucursal "
                    + "de un empleado existente."
            );
        }

        // Limpiar los textos recibidos.
        String nombre = limpiarTexto(empleado.getNombre());
        String primerApellido =
                limpiarTexto(empleado.getPrimerApellido());
        String segundoApellido =
                limpiarTexto(empleado.getSegundoApellido());
        String identificacion =
                limpiarTexto(empleado.getIdentificacion());
        String correo = limpiarTexto(empleado.getCorreo());
        String rol = limpiarTexto(empleado.getRol());

        // Preparar los datos para validarlos antes de modificar
        // el registro existente.
        Empleado datos = new Empleado();

        datos.setSucursal(sucursal);
        datos.setNombre(nombre);
        datos.setPrimerApellido(primerApellido);
        datos.setSegundoApellido(segundoApellido);
        datos.setIdentificacion(identificacion);
        datos.setCorreo(correo);
        datos.setRol(rol);
        datos.setFechaIngreso(empleado.getFechaIngreso());
        datos.setActivo(empleado.isActivo());

        Set<ConstraintViolation<Empleado>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Actualizar solamente los campos permitidos.
        empleadoGuardar.setSucursal(sucursal);
        empleadoGuardar.setNombre(nombre);
        empleadoGuardar.setPrimerApellido(primerApellido);
        empleadoGuardar.setSegundoApellido(segundoApellido);
        empleadoGuardar.setIdentificacion(identificacion);
        empleadoGuardar.setCorreo(correo);
        empleadoGuardar.setRol(rol);
        empleadoGuardar.setFechaIngreso(empleado.getFechaIngreso());
        empleadoGuardar.setActivo(empleado.isActivo());

        // Mantener el mismo rol en su cuenta de usuario.
        Usuario usuario = empleadoGuardar.getUsuario();

        if (usuario != null) {
            usuario.setRol(rol);

            // Desactivar su cuenta si se desactiva al empleado.
            if (!empleadoGuardar.isActivo()) {
                usuario.setActivo(false);
            }
        }

        try {
            // Ejecutar el guardado para detectar restricciones SQL.
            empleadoRepository.saveAndFlush(empleadoGuardar);

            if (usuario != null) {
                usuarioRepository.saveAndFlush(usuario);
            }

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar el empleado. "
                    + "Verifique que el correo no esté registrado "
                    + "en otro empleado y que los datos sean válidos.",
                    e
            );
        }
    }

    // Eliminar un empleado.
    @Transactional
    public void delete(Integer id) {

        validarId(id);

        Empleado empleado = empleadoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El empleado con ID " + id + " no existe."
                ));

        try {
            empleadoRepository.delete(empleado);
            empleadoRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el empleado porque tiene "
                    + "un usuario, compras, pedidos o movimientos asociados. "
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

    // Validar los roles permitidos para empleados.
    private void validarRol(String rol) {
        if (!"ADMIN".equals(rol)
                && !"MANTENIMIENTO".equals(rol)
                && !"COCINA".equals(rol)
                && !"MESERO".equals(rol)
                && !"CAJERO".equals(rol)) {
            throw new IllegalArgumentException(
                    "El rol del empleado no es válido."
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