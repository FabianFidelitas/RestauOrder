package com.restauorder.service;

import com.restauorder.domain.Cliente;
import com.restauorder.domain.Empleado;
import com.restauorder.domain.Usuario;
import com.restauorder.repository.ClienteRepository;
import com.restauorder.repository.EmpleadoRepository;
import com.restauorder.repository.UsuarioRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final ClienteRepository clienteRepository;
    private final Validator validator;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    // Obtener todos los usuarios o solamente los activos.
    @Transactional(readOnly = true)
    public List<Usuario> getUsuarios(boolean activo) {
        if (activo) {
            return usuarioRepository.findByActivoTrue();
        }

        return usuarioRepository.findAll();
    }

    // Obtener un usuario por ID.
    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuario(Integer id) {
        validarId(id);
        return usuarioRepository.findById(id);
    }

    // Obtener un usuario por correo.
    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorCorreo(String correo) {

        String correoLimpio = limpiarTexto(correo);

        if (correoLimpio == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el correo del usuario."
            );
        }

        return usuarioRepository.findByCorreo(correoLimpio);
    }

    // Registrar o modificar una cuenta desde la administración.
    @Transactional
    public void save(Usuario usuario) {

        if (usuario == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del usuario."
            );
        }

        Usuario usuarioGuardar;

        if (usuario.getId() == null) {
            usuarioGuardar = new Usuario();
        } else {
            validarId(usuario.getId());

            usuarioGuardar = usuarioRepository
                    .findById(usuario.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El usuario que desea modificar no existe."
                    ));
        }

        Integer empleadoId = usuario.getEmpleado() == null
                ? null
                : usuario.getEmpleado().getId();

        Integer clienteId = usuario.getCliente() == null
                ? null
                : usuario.getCliente().getId();

        boolean tieneEmpleado = empleadoId != null;
        boolean tieneCliente = clienteId != null;

        // Debe tener exactamente una de las dos relaciones.
        if (tieneEmpleado == tieneCliente) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un empleado o un cliente, "
                    + "pero no ambos."
            );
        }

        // No permitir que una cuenta existente cambie de propietario.
        if (usuarioGuardar.getId() != null) {

            Integer empleadoActualId =
                    usuarioGuardar.getEmpleado() == null
                    ? null
                    : usuarioGuardar.getEmpleado().getId();

            Integer clienteActualId =
                    usuarioGuardar.getCliente() == null
                    ? null
                    : usuarioGuardar.getCliente().getId();

            if (!Objects.equals(empleadoActualId, empleadoId)
                    || !Objects.equals(clienteActualId, clienteId)) {
                throw new IllegalArgumentException(
                        "No se puede cambiar el empleado o cliente "
                        + "de una cuenta existente."
                );
            }
        }

        Empleado empleado = null;
        Cliente cliente = null;
        String rol;

        if (tieneEmpleado) {

            validarId(empleadoId);

            empleado = empleadoRepository.findById(empleadoId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El empleado seleccionado no existe."
                    ));

            if (usuario.isActivo() && !empleado.isActivo()) {
                throw new IllegalArgumentException(
                        "No se puede activar la cuenta "
                        + "de un empleado inactivo."
                );
            }

            Usuario cuentaExistente = empleado.getUsuario();

            if (cuentaExistente != null
                    && !Objects.equals(
                            cuentaExistente.getId(),
                            usuarioGuardar.getId())) {
                throw new IllegalArgumentException(
                        "El empleado ya tiene una cuenta de usuario."
                );
            }

            // Utilizar el rol real del empleado.
            rol = empleado.getRol();

            if (!esRolEmpleadoValido(rol)) {
                throw new IllegalArgumentException(
                        "El empleado tiene un rol inválido."
                );
            }

        } else {

            validarId(clienteId);

            cliente = clienteRepository.findById(clienteId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El cliente seleccionado no existe."
                    ));

            Usuario cuentaExistente = cliente.getUsuario();

            if (cuentaExistente != null
                    && !Objects.equals(
                            cuentaExistente.getId(),
                            usuarioGuardar.getId())) {
                throw new IllegalArgumentException(
                        "El cliente ya tiene una cuenta de usuario."
                );
            }

            rol = "CLIENTE";
        }

        String correo = limpiarTexto(usuario.getCorreo());

        if (correo == null) {
            throw new IllegalArgumentException(
                    "El correo es obligatorio."
            );
        }

        boolean correoExiste;

        if (usuarioGuardar.getId() == null) {
            correoExiste = usuarioRepository.existsByCorreo(correo);
        } else {
            correoExiste = usuarioRepository.existsByCorreoAndIdNot(
                    correo,
                    usuarioGuardar.getId()
            );
        }

        if (correoExiste) {
            throw new IllegalArgumentException(
                    "El correo ya se encuentra registrado."
            );
        }

        // La contraseña recibida debe ser texto nuevo,
        // nunca el hash que ya está almacenado.
        String contrasenaNueva = usuario.getContrasena();
        String contrasenaGuardar = usuarioGuardar.getContrasena();

        if (contrasenaNueva == null || contrasenaNueva.isEmpty()) {

            if (usuarioGuardar.getId() == null) {
                throw new IllegalArgumentException(
                        "Debe indicar una contraseña para el nuevo usuario."
                );
            }

            // En una modificación, conservar la contraseña actual.

        } else {

            if (contrasenaNueva.isBlank()) {
                throw new IllegalArgumentException(
                        "La contraseña no puede contener solamente espacios."
                );
            }

            // BCrypt admite como máximo 72 bytes de entrada.
            if (contrasenaNueva.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException(
                        "La contraseña supera el máximo de 72 bytes. "
                        + "Los caracteres especiales pueden ocupar varios bytes."
                );
            }

            // No eliminar espacios ni modificar la contraseña.
            contrasenaGuardar = passwordEncoder.encode(contrasenaNueva);
        }

        // Validar los datos que realmente se almacenarán.
        Usuario datos = new Usuario();

        datos.setEmpleado(empleado);
        datos.setCliente(cliente);
        datos.setCorreo(correo);
        datos.setContrasena(contrasenaGuardar);
        datos.setRol(rol);
        datos.setActivo(usuario.isActivo());

        Set<ConstraintViolation<Usuario>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        usuarioGuardar.setEmpleado(empleado);
        usuarioGuardar.setCliente(cliente);
        usuarioGuardar.setCorreo(correo);
        usuarioGuardar.setContrasena(contrasenaGuardar);
        usuarioGuardar.setRol(rol);
        usuarioGuardar.setActivo(usuario.isActivo());

        try {
            usuarioRepository.saveAndFlush(usuarioGuardar);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar el usuario. "
                    + "El correo, empleado o cliente podría estar "
                    + "asociado a otra cuenta.",
                    e
            );
        }
    }

    // Eliminar una cuenta de usuario.
    @Transactional
    public void delete(Integer id) {

        validarId(id);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El usuario con ID " + id + " no existe."
                ));

        try {
            usuarioRepository.delete(usuario);
            usuarioRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el usuario "
                    + "porque tiene registros asociados.",
                    e
            );
        }
    }

    // Validar roles de empleados.
    private boolean esRolEmpleadoValido(String rol) {
        return "ADMIN".equals(rol)
                || "MANTENIMIENTO".equals(rol)
                || "COCINA".equals(rol)
                || "MESERO".equals(rol)
                || "CAJERO".equals(rol);
    }

    // Validar identificadores.
    private void validarId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un ID válido."
            );
        }
    }

    // Limpiar textos, excepto contraseñas.
    private String limpiarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }

        return texto.trim();
    }
}