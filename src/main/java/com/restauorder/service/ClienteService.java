package com.restauorder.service;
import static com.restauorder.service.Validaciones.limpiarTexto;

import com.restauorder.domain.Cliente;
import com.restauorder.domain.Empresa;
import com.restauorder.repository.ClienteRepository;
import com.restauorder.repository.EmpresaRepository;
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
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final EmpresaRepository empresaRepository;
    private final Validator validator;
    private final EmpresaService empresaContext;

    @Transactional(readOnly = true)
    public List<Cliente> getClientes() {
        return clienteRepository.findByEmpresa_Id(empresaContext.getEmpresaIdActual());
    }

    @Transactional(readOnly = true)
    public Optional<Cliente> getCliente(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID del cliente."
            );
        }
        return clienteRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual());
    }

    @Transactional(readOnly = true)
    public List<Cliente> getClientesPorEmpresa(Integer empresaId) {
        if (empresaId == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID de la empresa."
            );
        }
        empresaContext.validarEmpresa(empresaId);
        return clienteRepository.findByEmpresa_Id(empresaId);
    }

    @Transactional
    public void save(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del cliente."
            );
        }
        Cliente clienteGuardar;

        if (cliente.getId() == null) {
            clienteGuardar = new Cliente();
        } else {
            clienteGuardar = clienteRepository.findByIdAndEmpresa_Id(cliente.getId(), empresaContext.getEmpresaIdActual())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El cliente que desea modificar no existe."
                    ));
        }

        Integer empresaId = empresaContext.getEmpresaIdActual();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe."
                ));

        if (clienteGuardar.getId() != null
                && !clienteGuardar.getEmpresa().getId().equals(empresaId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la empresa de un cliente existente."
            );
        }

        String nombre = limpiarTexto(cliente.getNombre());
        String primerApellido = limpiarTexto(cliente.getPrimerApellido());
        String segundoApellido = limpiarTexto(cliente.getSegundoApellido());
        String telefono = limpiarTexto(cliente.getTelefono());
        String correo = limpiarTexto(cliente.getCorreo());
        String identificacion = limpiarTexto(cliente.getIdentificacion());

        Cliente datos = new Cliente();
        datos.setEmpresa(empresa);
        datos.setNombre(nombre);
        datos.setPrimerApellido(primerApellido);
        datos.setSegundoApellido(segundoApellido);
        datos.setTelefono(telefono);
        datos.setCorreo(correo);
        datos.setIdentificacion(identificacion);
        Set<ConstraintViolation<Cliente>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        if (identificacion != null) {
            boolean identificacionExiste;

            if (cliente.getId() == null) {
                identificacionExiste =
                        clienteRepository.existsByIdentificacion(
                                identificacion
                        );
            } else {
                identificacionExiste =
                        clienteRepository.existsByIdentificacionAndIdNot(
                                identificacion,
                                cliente.getId()
                        );
            }

            if (identificacionExiste) {
                throw new IllegalArgumentException(
                        "La identificación ya se encuentra registrada."
                );
            }
        }
        clienteGuardar.setEmpresa(empresa);
        clienteGuardar.setNombre(nombre);
        clienteGuardar.setPrimerApellido(primerApellido);
        clienteGuardar.setSegundoApellido(segundoApellido);
        clienteGuardar.setTelefono(telefono);
        clienteGuardar.setCorreo(correo);
        clienteGuardar.setIdentificacion(identificacion);
        clienteRepository.save(clienteGuardar);
    }

    @Transactional
    public void delete(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el cliente que desea eliminar."
            );
        }

        Cliente cliente = clienteRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El cliente con ID " + id + " no existe."
                ));
        try {
            clienteRepository.delete(cliente);
            clienteRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el cliente "
                    + "porque tiene usuarios o pedidos asociados.",
                    e
            );
        }
    }
}
