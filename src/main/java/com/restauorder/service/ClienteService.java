package com.restauorder.service;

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

    // Obtener todos los clientes.
    @Transactional(readOnly = true)
    public List<Cliente> getClientes() {
        return clienteRepository.findAll();
    }

    // Obtener un cliente por ID.
    @Transactional(readOnly = true)
    public Optional<Cliente> getCliente(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID del cliente."
            );
        }
        return clienteRepository.findById(id);
    }

    // Obtener los clientes de una empresa.
    @Transactional(readOnly = true)
    public List<Cliente> getClientesPorEmpresa(Integer empresaId) {
        if (empresaId == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID de la empresa."
            );
        }
        return clienteRepository.findByEmpresa_Id(empresaId);
    }

    // Registrar o modificar un cliente.
    @Transactional
    public void save(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del cliente."
            );
        }
        // Recuperar el registro existente cuando sea una modificación.
        Cliente clienteGuardar;

        if (cliente.getId() == null) {
            clienteGuardar = new Cliente();
        } else {
            clienteGuardar = clienteRepository.findById(cliente.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El cliente que desea modificar no existe."
                    ));
        }

        // Validar que se haya seleccionado una empresa.
        if (cliente.getEmpresa() == null
                || cliente.getEmpresa().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una empresa para el cliente."
            );
        }

        Integer empresaId = cliente.getEmpresa().getId();
        // Recuperar la empresa completa.
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe."
                ));

        // Conservar la empresa de los clientes existentes.
        if (clienteGuardar.getId() != null
                && !clienteGuardar.getEmpresa().getId().equals(empresaId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la empresa de un cliente existente."
            );
        }

        // Limpiar los textos antes de validarlos.
        String nombre = limpiarTexto(cliente.getNombre());
        String primerApellido = limpiarTexto(cliente.getPrimerApellido());
        String segundoApellido = limpiarTexto(cliente.getSegundoApellido());
        String telefono = limpiarTexto(cliente.getTelefono());
        String correo = limpiarTexto(cliente.getCorreo());
        String identificacion = limpiarTexto(cliente.getIdentificacion());

        // Preparar únicamente los datos que se pueden modificar.
        // No se reemplaza el usuario ni los pedidos del cliente.
        Cliente datos = new Cliente();
        datos.setEmpresa(empresa);
        datos.setNombre(nombre);
        datos.setPrimerApellido(primerApellido);
        datos.setSegundoApellido(segundoApellido);
        datos.setTelefono(telefono);
        datos.setCorreo(correo);
        datos.setIdentificacion(identificacion);
        // Aplicar las validaciones declaradas en Cliente.java.
        Set<ConstraintViolation<Cliente>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Mantener la regla existente:
        // una identificación no puede repetirse entre clientes.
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
        // Actualizar solamente los campos permitidos.
        clienteGuardar.setEmpresa(empresa);
        clienteGuardar.setNombre(nombre);
        clienteGuardar.setPrimerApellido(primerApellido);
        clienteGuardar.setSegundoApellido(segundoApellido);
        clienteGuardar.setTelefono(telefono);
        clienteGuardar.setCorreo(correo);
        clienteGuardar.setIdentificacion(identificacion);
        clienteRepository.save(clienteGuardar);
    }

    // Eliminar un cliente.
    @Transactional
    public void delete(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el cliente que desea eliminar."
            );
        }

        Cliente cliente = clienteRepository.findById(id)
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
    // Quitar espacios externos y convertir textos vacíos en null.
    private String limpiarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }

        return texto.trim();
    }
}