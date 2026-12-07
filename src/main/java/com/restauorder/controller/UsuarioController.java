package com.restauorder.controller;

import com.restauorder.domain.Cliente;
import com.restauorder.domain.Empleado;
import com.restauorder.domain.Usuario;
import com.restauorder.service.ClienteService;
import com.restauorder.service.EmpleadoService;
import com.restauorder.service.UsuarioService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/usuario")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final EmpleadoService empleadoService;
    private final ClienteService clienteService;
    private final MessageSource messageSource;

    // Datos del formulario. No contiene la contraseña almacenada.
    @Getter
    @Setter
    public static class UsuarioFormulario {

        private Integer id;
        private Integer empleadoId;
        private Integer clienteId;
        private String correo;
        private String contrasena;
        private boolean activo = true;
    }

    // Permitir solamente los campos administrables.
    // El rol lo determina el servicio.
    @InitBinder("usuario")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "empleadoId",
                "clienteId",
                "correo",
                "contrasena",
                "activo"
        );
    }

    // Mostrar las cuentas y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        model.addAttribute("usuario", new UsuarioFormulario());

        return "usuario/listado";
    }

    // Mostrar el formulario de modificación.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Usuario usuario = usuarioService.getUsuario(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El usuario seleccionado no existe."
                    ));

            UsuarioFormulario formulario = new UsuarioFormulario();

            formulario.setId(usuario.getId());
            formulario.setCorreo(usuario.getCorreo());
            formulario.setActivo(usuario.isActivo());

            if (usuario.getEmpleado() != null) {
                formulario.setEmpleadoId(
                        usuario.getEmpleado().getId()
                );
            }

            if (usuario.getCliente() != null) {
                formulario.setClienteId(
                        usuario.getCliente().getId()
                );
            }

            // No copiar la contraseña almacenada al formulario.
            formulario.setContrasena("");

            model.addAttribute("usuario", formulario);
            cargarDatos(model);

            return "usuario/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/usuario/listado";
        }
    }

    // Registrar o modificar una cuenta.
    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute("usuario") UsuarioFormulario formulario,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "usuario.error.validacion",
                            "Revise los datos ingresados del usuario."
                    )
            );

            return "redirect:/usuario/listado";
        }

        try {
            Usuario usuario = new Usuario();

            usuario.setId(formulario.getId());
            usuario.setCorreo(formulario.getCorreo());
            usuario.setContrasena(formulario.getContrasena());
            usuario.setActivo(formulario.isActivo());

            if (formulario.getEmpleadoId() != null) {
                Empleado empleado = new Empleado();
                empleado.setId(formulario.getEmpleadoId());

                usuario.setEmpleado(empleado);
            }

            if (formulario.getClienteId() != null) {
                Cliente cliente = new Cliente();
                cliente.setId(formulario.getClienteId());

                usuario.setCliente(cliente);
            }

            // El servicio valida los datos, recupera las relaciones,
            // asigna el rol y procesa la contraseña.
            usuarioService.save(usuario);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "El usuario se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar una cuenta de usuario");

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "usuario.error.integridad",
                            "No se pudo guardar el usuario. "
                            + "El correo, empleado o cliente "
                            + "podría estar asociado a otra cuenta."
                    )
            );

        } catch (Exception e) {
            log.error(
                    "Error inesperado al guardar una cuenta: {}",
                    e.getClass().getSimpleName()
            );

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "usuario.error.guardar",
                            "Ocurrió un error al guardar el usuario."
                    )
            );
        }

        return "redirect:/usuario/listado";
    }

    // Eliminar una cuenta.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idUsuario") Integer idUsuario,
            RedirectAttributes redirectAttributes) {

        try {
            usuarioService.delete(idUsuario);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "El usuario se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar una cuenta de usuario");

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar el usuario "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error(
                    "Error inesperado al eliminar una cuenta: {}",
                    e.getClass().getSimpleName()
            );

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "usuario.error.eliminar",
                            "Ocurrió un error al eliminar el usuario."
                    )
            );
        }

        return "redirect:/usuario/listado";
    }

    // Preparar los datos de las vistas sin incluir contraseñas.
    private void cargarDatos(Model model) {

        model.addAttribute("seccionAdmin", "usuarios");
        List<Map<String, Object>> usuarios = new ArrayList<>();

        for (Usuario usuario : usuarioService.getUsuarios(false)) {

            Map<String, Object> datos = new LinkedHashMap<>();

            datos.put("id", usuario.getId());
            datos.put("correo", usuario.getCorreo());
            datos.put("rol", usuario.getRol().getCodigo());
            datos.put("activo", usuario.isActivo());

            if (usuario.getEmpleado() != null) {
                Empleado empleado = usuario.getEmpleado();

                datos.put("tipo", "EMPLEADO");
                datos.put(
                        "nombrePersona",
                        nombreCompleto(
                                empleado.getNombre(),
                                empleado.getPrimerApellido(),
                                empleado.getSegundoApellido()
                        )
                );

            } else if (usuario.getCliente() != null) {
                Cliente cliente = usuario.getCliente();

                datos.put("tipo", "CLIENTE");
                datos.put(
                        "nombrePersona",
                        nombreCompleto(
                                cliente.getNombre(),
                                cliente.getPrimerApellido(),
                                cliente.getSegundoApellido()
                        )
                );

            } else {
                datos.put("tipo", "SIN ASOCIAR");
                datos.put("nombrePersona", "");
            }

            usuarios.add(datos);
        }

        List<Map<String, Object>> empleados = new ArrayList<>();

        for (Empleado empleado : empleadoService.getEmpleados(false)) {

            Map<String, Object> datos = new LinkedHashMap<>();

            datos.put("id", empleado.getId());
            datos.put(
                    "nombreCompleto",
                    nombreCompleto(
                            empleado.getNombre(),
                            empleado.getPrimerApellido(),
                            empleado.getSegundoApellido()
                    )
            );
            datos.put("activo", empleado.isActivo());
            datos.put("disponible", empleado.isActivo() && empleado.getUsuario() == null);

            empleados.add(datos);
        }

        List<Map<String, Object>> clientes = new ArrayList<>();

        for (Cliente cliente : clienteService.getClientes()) {

            Map<String, Object> datos = new LinkedHashMap<>();

            datos.put("id", cliente.getId());
            datos.put(
                    "nombreCompleto",
                    nombreCompleto(
                            cliente.getNombre(),
                            cliente.getPrimerApellido(),
                            cliente.getSegundoApellido()
                    )
            );
            datos.put("disponible", cliente.getUsuario() == null);

            clientes.add(datos);
        }

        model.addAttribute("usuarios", usuarios);
        model.addAttribute("totalUsuarios", usuarios.size());
        model.addAttribute("empleados", empleados);
        model.addAttribute("clientes", clientes);
    }

    // Construir el nombre que se mostrará en las vistas.
    private String nombreCompleto(
            String nombre,
            String primerApellido,
            String segundoApellido) {

        return String.join(
                " ",
                nombre == null ? "" : nombre,
                primerApellido == null ? "" : primerApellido,
                segundoApellido == null ? "" : segundoApellido
        ).trim();
    }

    // Consultar messages.properties con un texto de respaldo.
    private String mensaje(String codigo, String textoPredeterminado) {

        return messageSource.getMessage(
                codigo,
                null,
                textoPredeterminado,
                Locale.getDefault()
        );
    }
}