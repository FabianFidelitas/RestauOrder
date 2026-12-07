package com.restauorder.service;

import static com.restauorder.service.Validaciones.limpiarTexto;
import static com.restauorder.service.Validaciones.validarId;

import com.restauorder.domain.Empresa;
import com.restauorder.domain.Sucursal;
import com.restauorder.domain.Usuario;
import com.restauorder.repository.EmpresaRepository;
import com.restauorder.repository.SucursalRepository;
import com.restauorder.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SucursalRepository sucursalRepository;
    private final Validator validator;
    private final HttpServletRequest request;

    public static final String SESSION_EMPRESA_ID = "restauorder.empresaActivaId";
    public static final String SESSION_SUCURSAL_GERENTE_ID = "restauorder.sucursalGerenteActivaId";

    public boolean esAdministrador() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public boolean esGerente() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_GERENTE".equals(a.getAuthority()));
    }

    /** Empresa fija del gerente: se obtiene de la sucursal asignada a su empleado. */
    public Optional<Integer> getEmpresaIdAsignadaAlUsuarioOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        Usuario usuario = usuarioRepository.findOneByCorreo(auth.getName()).orElse(null);
        if (usuario == null || usuario.getEmpleado() == null
                || usuario.getEmpleado().getSucursal() == null
                || usuario.getEmpleado().getSucursal().getEmpresa() == null) {
            return Optional.empty();
        }
        Integer empresaId = usuario.getEmpleado().getSucursal().getEmpresa().getId();
        return empresaRepository.findByIdAndActivaTrue(empresaId).map(Empresa::getId);
    }

    /** Sucursales activas dentro de la única empresa asignada al gerente. */
    @Transactional(readOnly = true)
    public List<Sucursal> getSucursalesDisponiblesGerente() {
        if (!esGerente()) {
            throw new AccessDeniedException("Solo un gerente puede consultar este selector.");
        }
        Integer empresaId = getEmpresaIdAsignadaAlUsuarioOptional().orElseThrow(() ->
                new AccessDeniedException("El gerente no tiene una empresa activa asignada."));
        return sucursalRepository.findByEmpresa_IdAndActivaTrue(empresaId);
    }

    /** Cambia la sucursal de trabajo del gerente sin cambiar su empresa asignada. */
    public void seleccionarSucursalGerente(Integer sucursalId) {
        if (!esGerente()) {
            throw new AccessDeniedException("Solo un gerente puede cambiar la sucursal activa.");
        }
        if (sucursalId == null || sucursalId <= 0) {
            throw new IllegalArgumentException("Seleccione una sucursal válida.");
        }
        Integer empresaId = getEmpresaIdAsignadaAlUsuarioOptional().orElseThrow(() ->
                new AccessDeniedException("El gerente no tiene una empresa activa asignada."));
        Sucursal sucursal = sucursalRepository.findByIdAndEmpresa_Id(sucursalId, empresaId)
                .filter(Sucursal::isActiva)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La sucursal no está activa o no pertenece a su empresa."));
        request.getSession(true).setAttribute(SESSION_SUCURSAL_GERENTE_ID, sucursal.getId());
    }

    /** Sucursal escogida por el gerente, validada contra su empresa fija. */
    public Optional<Integer> getSucursalGerenteActualIdOptional() {
        if (!esGerente()) return Optional.empty();
        HttpSession session = request.getSession(false);
        if (session == null) return Optional.empty();
        Object valor = session.getAttribute(SESSION_SUCURSAL_GERENTE_ID);
        if (!(valor instanceof Number numero)) return Optional.empty();
        Integer sucursalId = numero.intValue();
        Integer empresaId = getEmpresaIdAsignadaAlUsuarioOptional().orElse(null);
        if (empresaId == null) return Optional.empty();
        Optional<Sucursal> sucursal = sucursalRepository.findByIdAndEmpresa_Id(sucursalId, empresaId)
                .filter(Sucursal::isActiva);
        if (sucursal.isEmpty()) {
            session.removeAttribute(SESSION_SUCURSAL_GERENTE_ID);
            return Optional.empty();
        }
        return sucursal.map(Sucursal::getId);
    }

    public Optional<Sucursal> getSucursalGerenteActualOptional() {
        return getSucursalGerenteActualIdOptional().flatMap(sucursalRepository::findById);
    }

    public Integer getSucursalGerenteActualId() {
        return getSucursalGerenteActualIdOptional().orElseThrow(() ->
                new AccessDeniedException("Debe seleccionar una sucursal para administrar."));
    }

    public boolean haySucursalGerenteSeleccionada() {
        return getSucursalGerenteActualIdOptional().isPresent();
    }

    /** En operaciones de gerente, el identificador debe coincidir con la sucursal seleccionada. */
    public void validarSucursalGerente(Integer sucursalId) {
        if (esGerente() && (sucursalId == null || !sucursalId.equals(getSucursalGerenteActualId()))) {
            throw new AccessDeniedException("No tiene permiso para consultar o modificar datos de otra sucursal.");
        }
    }

    public boolean esSucursalGerenteActual(Integer sucursalId) {
        return !esGerente() || (sucursalId != null
                && getSucursalGerenteActualIdOptional().filter(sucursalId::equals).isPresent());
    }

    /**
     * Sucursal operativa asignada al usuario autenticado.
     * Se utiliza en módulos que no permiten cambiar de sucursal desde la interfaz.
     */
    @Transactional(readOnly = true)
    public Optional<Sucursal> getSucursalAsignadaAlUsuarioOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }

        Usuario usuario = usuarioRepository.findOneByCorreo(auth.getName()).orElse(null);
        if (usuario == null || usuario.getEmpleado() == null
                || usuario.getEmpleado().getSucursal() == null) {
            return Optional.empty();
        }

        Integer empresaId = getEmpresaIdActualOptional().orElse(null);
        Integer sucursalId = usuario.getEmpleado().getSucursal().getId();
        if (empresaId == null || sucursalId == null) {
            return Optional.empty();
        }

        return sucursalRepository.findByIdAndEmpresa_Id(sucursalId, empresaId)
                .filter(Sucursal::isActiva);
    }

    /**
     * Evita que un usuario operativo consulte o actualice pedidos de otra sucursal
     * manipulando el parámetro sucursalId. El administrador conserva el selector.
     */
    public void validarSucursalCocina(Integer sucursalId) {
        if (esAdministrador()) {
            return;
        }

        Integer sucursalAsignada = (esGerente()
                ? getSucursalGerenteActualOptional()
                : getSucursalAsignadaAlUsuarioOptional())
                .map(Sucursal::getId)
                .orElseThrow(() -> new AccessDeniedException(
                        "La cuenta no tiene una sucursal activa asignada."));

        if (sucursalId == null || !sucursalAsignada.equals(sucursalId)) {
            throw new AccessDeniedException(
                    "Solo puede consultar y administrar pedidos de la sucursal activa de su sesión.");
        }
    }

    public Optional<Integer> getEmpresaIdActualOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }

        if (esAdministrador()) {
            HttpSession session = request.getSession(false);
            if (session == null) return Optional.empty();
            Object valor = session.getAttribute(SESSION_EMPRESA_ID);
            if (!(valor instanceof Number numero)) return Optional.empty();
            Integer id = numero.intValue();
            return empresaRepository.findByIdAndActivaTrue(id).map(Empresa::getId);
        }

        Usuario usuario = usuarioRepository.findOneByCorreo(auth.getName()).orElse(null);
        if (usuario == null) return Optional.empty();
        if (usuario.getEmpleado() != null
                && usuario.getEmpleado().getSucursal() != null
                && usuario.getEmpleado().getSucursal().getEmpresa() != null) {
            Integer empresaId = usuario.getEmpleado().getSucursal().getEmpresa().getId();
            return empresaRepository.findByIdAndActivaTrue(empresaId).map(Empresa::getId);
        }
        if (usuario.getCliente() != null && usuario.getCliente().getEmpresa() != null) {
            Integer empresaId = usuario.getCliente().getEmpresa().getId();
            return empresaRepository.findByIdAndActivaTrue(empresaId).map(Empresa::getId);
        }
        return Optional.empty();
    }

    public Integer getEmpresaIdActual() {
        return getEmpresaIdActualOptional().orElseThrow(() ->
                new AccessDeniedException(
                        esAdministrador()
                        ? "Debe seleccionar una empresa para administrar."
                        : "La cuenta no tiene una empresa asignada."
                ));
    }

    public Optional<Empresa> getEmpresaActualOptional() {
        return getEmpresaIdActualOptional().flatMap(empresaRepository::findByIdAndActivaTrue);
    }

    public List<Empresa> getEmpresasActivas() {
        return empresaRepository.findByActivaTrue();
    }

    public void seleccionarEmpresa(Integer empresaId) {
        if (!esAdministrador()) {
            throw new AccessDeniedException("Solo un administrador puede cambiar la empresa activa.");
        }
        if (empresaId == null || empresaId <= 0) {
            throw new IllegalArgumentException("Seleccione una empresa válida.");
        }
        Empresa empresa = empresaRepository.findByIdAndActivaTrue(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe o está inactiva."));
        request.getSession(true).setAttribute(SESSION_EMPRESA_ID, empresa.getId());
    }

    public boolean hayEmpresaSeleccionada() {
        return getEmpresaIdActualOptional().isPresent();
    }

    public void validarEmpresa(Integer empresaId) {
        if (empresaId == null || !empresaId.equals(getEmpresaIdActual())) {
            throw new AccessDeniedException("No tiene permiso para consultar o modificar datos de otra empresa.");
        }
    }

    // Desde los módulos operativos solo se expone la empresa de la sesión.
    // El selector global de ROLE_ADMIN usa getEmpresasActivas().
    @Transactional(readOnly = true)
    public List<Empresa> getEmpresas(boolean activa) {
        Empresa actual = this.getEmpresaActualOptional().orElseThrow(() ->
                new org.springframework.security.access.AccessDeniedException(
                        "No hay una empresa activa seleccionada."));
        return activa && !actual.isActiva() ? List.of() : List.of(actual);
    }

    private void requerirAdministrador() {
        if (!esAdministrador()) {
            throw new AccessDeniedException("Solo un administrador puede gestionar empresas.");
        }
    }

    @Transactional(readOnly = true)
    public List<Empresa> getEmpresasParaAdministrar() {
        requerirAdministrador();
        return empresaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Empresa> getEmpresa(Integer id) {
        requerirAdministrador();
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

        requerirAdministrador();
        Empresa empresaGuardar = empresa.getId() == null
                ? new Empresa()
                : empresaRepository.findById(empresa.getId()).orElseThrow(() ->
                        new IllegalArgumentException("La empresa que desea editar ya no existe."));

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
        requerirAdministrador();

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
}
