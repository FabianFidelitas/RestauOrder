package com.restauorder.controller;

import com.restauorder.domain.Cliente;
import com.restauorder.service.ClienteService;
import com.restauorder.service.EmpresaService;
import jakarta.validation.Valid;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/cliente")
public class ClienteController {

    private final ClienteService clienteService;
    private final EmpresaService empresaContext;
    private final MessageSource messageSource;

    // Permitir solamente los campos del formulario.
    @InitBinder("cliente")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "nombre",
                "primerApellido",
                "segundoApellido",
                "telefono",
                "correo",
                "identificacion"
        );
    }

    @ModelAttribute("cliente")
    public Cliente clienteDelFormulario() {
        Cliente cliente = new Cliente();
        cliente.setEmpresa(empresaContext.getEmpresaActualOptional().orElseThrow());
        return cliente;
    }

    // Mostrar los clientes y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        return "cliente/listado";
    }

    // Mostrar el formulario para modificar un cliente.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Cliente cliente = clienteService.getCliente(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El cliente seleccionado no existe."
                    ));

            model.addAttribute("cliente", cliente);
            cargarDatos(model);

            return "cliente/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/cliente/listado";
        }
    }

    // Registrar o modificar un cliente.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("cliente") Cliente cliente,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "cliente.error.validacion",
                            "Revise los datos ingresados del cliente."
                    )
            );

            return "redirect:/cliente/listado";
        }

        try {
            clienteService.save(cliente);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "El cliente se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar el cliente", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "cliente.error.integridad",
                            "No se pudo guardar el cliente. "
                            + "Revise que la identificación no esté repetida "
                            + "y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar el cliente", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "cliente.error.guardar",
                            "Ocurrió un error al guardar el cliente."
                    )
            );
        }

        return "redirect:/cliente/listado";
    }

    // Eliminar un cliente.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idCliente") Integer idCliente,
            RedirectAttributes redirectAttributes) {

        try {
            clienteService.delete(idCliente);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "El cliente se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar el cliente", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar el cliente "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar el cliente", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "cliente.error.eliminar",
                            "Ocurrió un error al eliminar el cliente."
                    )
            );
        }

        return "redirect:/cliente/listado";
    }

    // Cargar los datos utilizados por las vistas.
    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "clientes");

        var clientes = clienteService.getClientes();

        model.addAttribute("clientes", clientes);
        model.addAttribute("totalClientes", clientes.size());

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