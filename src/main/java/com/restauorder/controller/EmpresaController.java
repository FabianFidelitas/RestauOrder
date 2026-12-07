package com.restauorder.controller;

import com.restauorder.domain.Empresa;
import com.restauorder.domain.Usuario;
import com.restauorder.domain.Empleado;
import com.restauorder.domain.Cliente;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.UsuarioRepository;
import com.restauorder.service.EmpresaService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.format.DateTimeFormatter;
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
@RequestMapping("/empresa")
public class EmpresaController {

    private final EmpresaService empresaService;
    private final MessageSource messageSource;

    // Permitir solamente los campos del formulario.
    @InitBinder("empresa")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "descripcion",
                "nombreEmpresa",
                "cedulaJuridica",
                "correo",
                "telefono",
                "moneda",
                "activa"
        );
    }

    // Mostrar las empresas y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        model.addAttribute("empresa", new Empresa());

        return "empresa/listado";
    }

    // Mostrar el formulario para modificar una empresa.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Empresa empresa = empresaService.getEmpresa(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La empresa seleccionada no existe."
                    ));

            model.addAttribute("empresa", empresa);
            cargarDatos(model);

            return "empresa/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/empresa/listado";
        }
    }

    // Registrar o modificar una empresa.
    @PostMapping({"/guardar", "/modificar/{id}"})
    public String guardar(
            @PathVariable(name = "id", required = false) Integer id,
            @Valid @ModelAttribute("empresa") Empresa empresa,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.validacion",
                            "Revise los datos ingresados de la empresa."
                    )
            );

            return "redirect:/empresa/listado";
        }

        try {
            empresa.setId(id);
            empresaService.save(empresa);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "La empresa se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.integridad",
                            "No se pudo guardar la empresa. "
                            + "Revise que la cédula jurídica no esté repetida "
                            + "y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.guardar",
                            "Ocurrió un error al guardar la empresa."
                    )
            );
        }

        return "redirect:/empresa/listado";
    }

    // Eliminar una empresa.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idEmpresa") Integer idEmpresa,
            RedirectAttributes redirectAttributes) {

        try {
            empresaService.delete(idEmpresa);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "La empresa se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar la empresa "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.eliminar",
                            "Ocurrió un error al eliminar la empresa."
                    )
            );
        }

        return "redirect:/empresa/listado";
    }

    // Cargar los datos utilizados por las vistas.
    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "empresas");

        var empresas = empresaService.getEmpresasParaAdministrar();
        model.addAttribute("empresas", empresas);
        model.addAttribute("totalEmpresas", empresas.size());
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


    /**
     * Interceptor del contexto multiempresa.
     * Se mantiene dentro del controlador de empresa para concentrar aquí
     * las clases propias del módulo, sin archivos auxiliares adicionales.
     */
    public static class EmpresaContextInterceptor implements HandlerInterceptor {

        private final EmpresaService empresaService;

        public EmpresaContextInterceptor(EmpresaService empresaService) {
            this.empresaService = empresaService;
        }

        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                Object handler) throws Exception {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()
                    || "anonymousUser".equals(auth.getPrincipal())) {
                return true;
            }

            if (empresaService.esAdministrador() && !empresaService.hayEmpresaSeleccionada()) {
                response.sendRedirect(request.getContextPath() + "/administrador/seleccionar-empresa");
                return false;
            }

            if (empresaService.esGerente() && !empresaService.haySucursalGerenteSeleccionada()) {
                response.sendRedirect(request.getContextPath() + "/gerente/seleccionar-sucursal");
                return false;
            }

            if (!empresaService.hayEmpresaSeleccionada()) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "La cuenta no tiene una empresa asignada.");
                return false;
            }
            return true;
        }
    }

    /** Agrega al modelo la empresa activa de la sesión cuando existe. */
    @ControllerAdvice
    public static class EmpresaModelAdvice {

        private final EmpresaService empresaService;
        private final UsuarioRepository usuarioRepository;

        public EmpresaModelAdvice(EmpresaService empresaService, UsuarioRepository usuarioRepository) {
            this.empresaService = empresaService;
            this.usuarioRepository = usuarioRepository;
        }

        @ModelAttribute
        public void agregarEmpresaActual(Model model, HttpServletRequest request) {
            boolean gerente = empresaService.esGerente();
            boolean administrador = empresaService.esAdministrador();
            model.addAttribute("esGerente", gerente);
            model.addAttribute("esAdministrador", administrador);
            model.addAttribute("rutaInicioPanel", gerente ? "/gerente/inicio" : "/administrador/inicio");
            model.addAttribute("etiquetaPanel", gerente ? "GERENCIA" : "ADMINISTRACIÓN");
            model.addAttribute("navAdminActual", detectarSeccionAdmin(request, administrador || gerente));

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            Usuario usuarioSesion = null;
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                model.addAttribute("correoAdministrador", auth.getName());
                usuarioSesion = usuarioRepository.findOneByCorreo(auth.getName()).orElse(null);
            }

            Empresa empresaActiva = empresaService.getEmpresaActualOptional().orElse(null);
            if (empresaActiva != null) {
                model.addAttribute("empresaActual", empresaActiva);
                model.addAttribute("empresaActualId", empresaActiva.getId());
            }

            Sucursal sucursalActivaGerente = null;
            if (gerente) {
                sucursalActivaGerente = empresaService.getSucursalGerenteActualOptional().orElse(null);
                if (sucursalActivaGerente != null) {
                    model.addAttribute("sucursalActual", sucursalActivaGerente);
                    model.addAttribute("sucursalActualId", sucursalActivaGerente.getId());
                }
                model.addAttribute("sucursalesDisponiblesGerente", empresaService.getSucursalesDisponiblesGerente());
            }

            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                model.addAttribute("perfilUsuario", construirPerfilUsuario(
                        usuarioSesion, auth, empresaActiva, sucursalActivaGerente));
            }
        }

        /** Datos de presentación seguros para mostrar el perfil, sin exponer la entidad Usuario ni su contraseña. */
        private Map<String, String> construirPerfilUsuario(Usuario usuario, Authentication auth,
                Empresa empresaActiva, Sucursal sucursalActivaGerente) {
            Map<String, String> perfil = new LinkedHashMap<>();
            String codigoRol = usuario != null && usuario.getRol() != null
                    ? usuario.getRol().getCodigo() : obtenerRolDesdeAutenticacion(auth);
            String nombreRol = nombreRol(codigoRol);
            String iniciales = inicialesRol(codigoRol);
            String nombreCompleto = auth != null ? auth.getName() : "Usuario";
            String identificacion = "No registrada";
            String telefono = "No registrado";
            String fechaIngreso = "No aplica";
            String nombreSucursal = "No asignada";
            String nombreEmpresa = empresaActiva != null ? empresaActiva.getNombreEmpresa() : "No asignada";
            String estado = usuario == null || usuario.isActivo() ? "Activa" : "Inactiva";

            if (usuario != null) {
                Empleado empleado = usuario.getEmpleado();
                Cliente cliente = usuario.getCliente();
                if (empleado != null) {
                    nombreCompleto = unirNombre(empleado.getNombre(), empleado.getPrimerApellido(), empleado.getSegundoApellido());
                    identificacion = textoSeguro(empleado.getIdentificacion(), "No registrada");
                    if (empleado.getFechaIngreso() != null) {
                        fechaIngreso = empleado.getFechaIngreso().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                    }
                    Sucursal sucursalEmpleado = sucursalActivaGerente != null
                            ? sucursalActivaGerente : empleado.getSucursal();
                    if (sucursalEmpleado != null) {
                        nombreSucursal = textoSeguro(sucursalEmpleado.getNombre(), "No asignada");
                        if (empresaActiva == null && sucursalEmpleado.getEmpresa() != null) {
                            nombreEmpresa = textoSeguro(sucursalEmpleado.getEmpresa().getNombreEmpresa(), "No asignada");
                        }
                    }
                } else if (cliente != null) {
                    nombreCompleto = unirNombre(cliente.getNombre(), cliente.getPrimerApellido(), cliente.getSegundoApellido());
                    identificacion = textoSeguro(cliente.getIdentificacion(), "No registrada");
                    telefono = textoSeguro(cliente.getTelefono(), "No registrado");
                    if (empresaActiva == null && cliente.getEmpresa() != null) {
                        nombreEmpresa = textoSeguro(cliente.getEmpresa().getNombreEmpresa(), "No asignada");
                    }
                }
                estado = usuario.isActivo() ? "Activa" : "Inactiva";
            }

            // La etiqueta de la barra lateral identifica el rol, no cambia al navegar entre módulos.
            perfil.put("iniciales", iniciales);
            perfil.put("etiqueta", nombreRol);
            perfil.put("subtitulo", subtituloRol(codigoRol));
            perfil.put("nombreCompleto", textoSeguro(nombreCompleto, "Usuario"));
            perfil.put("correo", auth != null ? textoSeguro(auth.getName(), "No registrado") : "No registrado");
            perfil.put("rol", nombreRol);
            perfil.put("identificacion", identificacion);
            perfil.put("telefono", telefono);
            perfil.put("fechaIngreso", fechaIngreso);
            perfil.put("sucursal", nombreSucursal);
            perfil.put("empresa", nombreEmpresa);
            perfil.put("estado", estado);
            return perfil;
        }

        private String obtenerRolDesdeAutenticacion(Authentication auth) {
            if (auth == null) return "USUARIO";
            return auth.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .filter(a -> a != null && a.startsWith("ROLE_"))
                    .map(a -> a.substring(5))
                    .findFirst().orElse("USUARIO");
        }

        private String nombreRol(String codigo) {
            if (codigo == null) return "Usuario";
            return switch (codigo.toUpperCase(Locale.ROOT)) {
                case "ADMIN" -> "Administrador";
                case "GERENTE" -> "Gerente";
                case "COCINA" -> "Cocina";
                case "CAJERO" -> "Cajero";
                case "MESERO" -> "Mesero";
                case "MANTENIMIENTO" -> "Mantenimiento";
                case "MENU", "CLIENTE" -> "Cliente";
                default -> "Usuario";
            };
        }

        private String inicialesRol(String codigo) {
            if (codigo == null) return "US";
            return switch (codigo.toUpperCase(Locale.ROOT)) {
                case "ADMIN" -> "AD";
                case "GERENTE" -> "GE";
                case "COCINA" -> "CK";
                case "CAJERO" -> "CJ";
                case "MESERO" -> "ME";
                case "MANTENIMIENTO" -> "MT";
                case "MENU", "CLIENTE" -> "CL";
                default -> "US";
            };
        }

        private String subtituloRol(String codigo) {
            if (codigo == null) return "Acceso al sistema";
            return switch (codigo.toUpperCase(Locale.ROOT)) {
                case "ADMIN" -> "Panel de control";
                case "GERENTE" -> "Gestión de sucursal";
                case "COCINA" -> "Área de cocina";
                case "CAJERO" -> "Área de caja";
                case "MESERO" -> "Área de servicio";
                case "MANTENIMIENTO" -> "Área de mantenimiento";
                case "MENU", "CLIENTE" -> "Portal cliente";
                default -> "Acceso al sistema";
            };
        }

        private String unirNombre(String nombre, String primerApellido, String segundoApellido) {
            String completo = ((nombre == null ? "" : nombre) + " "
                    + (primerApellido == null ? "" : primerApellido) + " "
                    + (segundoApellido == null ? "" : segundoApellido)).trim().replaceAll("\\s+", " ");
            return completo.isBlank() ? "Usuario" : completo;
        }

        private String textoSeguro(String valor, String defecto) {
            return valor == null || valor.isBlank() ? defecto : valor;
        }

        /** Determina qué área debe resaltarse en la navegación transversal de ADMIN y GERENTE. */
        private String detectarSeccionAdmin(HttpServletRequest request, boolean panelTransversal) {
            if (!panelTransversal || request == null) {
                return "";
            }
            String uri = request.getRequestURI();
            String contexto = request.getContextPath();
            if (contexto != null && !contexto.isEmpty() && uri.startsWith(contexto)) {
                uri = uri.substring(contexto.length());
            }
            if (uri.startsWith("/cocina/" ) || "/cocina".equals(uri)) return "cocina";
            if (uri.startsWith("/cajero/" ) || "/cajero".equals(uri)) return "caja";
            if (uri.startsWith("/mesero/" ) || "/mesero".equals(uri)) return "meseros";
            if (uri.startsWith("/mantenimiento/" ) || "/mantenimiento".equals(uri)) return "mantenimiento";
            if (uri.startsWith("/menu/" ) || "/menu".equals(uri)) return "menu";
            if (uri.startsWith("/pago/") || uri.startsWith("/factura/")) return "caja";
            return "administracion";
        }
    }

}
