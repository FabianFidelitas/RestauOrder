package com.restauorder.service;

import com.restauorder.domain.Categoria;
import com.restauorder.domain.Empresa;
import com.restauorder.repository.CategoriaRepository;
import com.restauorder.repository.EmpresaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EmpresaRepository empresaRepository;
    private final EmpresaService empresaContext;

    // Obtener todas las categorías.
    @Transactional(readOnly = true)
    public List<Categoria> getCategorias() {
        return categoriaRepository.findByEmpresa_Id(empresaContext.getEmpresaIdActual());
    }

    // Obtener una categoría por ID.
    @Transactional(readOnly = true)
    public Optional<Categoria> getCategoria(Integer id) {
        return categoriaRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual());
    }

    // Obtener las categorías de una empresa.
    @Transactional(readOnly = true)
    public List<Categoria> getCategoriasPorEmpresa(Integer empresaId) {
        empresaContext.validarEmpresa(empresaId);
        return categoriaRepository.findByEmpresa_Id(empresaId);
    }

    // Registrar o modificar una categoría.
    @Transactional
    public void save(Categoria categoria) {

        if (categoria == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos de la categoría."
            );
        }

        // Si se está modificando, recuperar el registro existente.
        Categoria categoriaGuardar;

        if (categoria.getId() == null) {
            categoriaGuardar = new Categoria();
        } else {
            categoriaGuardar = categoriaRepository
                    .findByIdAndEmpresa_Id(categoria.getId(), empresaContext.getEmpresaIdActual())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La categoría que desea modificar no existe."
                    ));
        }

        // Validar que se haya seleccionado una empresa.
        // La empresa procede de la sesión, nunca del formulario.
        Integer empresaId = empresaContext.getEmpresaIdActual();

        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe."
                ));

        // Evitar trasladar una categoría existente a otra empresa.
        if (categoriaGuardar.getId() != null
                && !categoriaGuardar.getEmpresa().getId()
                        .equals(empresaId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la empresa de una categoría existente."
            );
        }

        // Validar y limpiar el nombre.
        if (categoria.getNombre() == null
                || categoria.getNombre().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la categoría es obligatorio."
            );
        }
        String nombre = categoria.getNombre().trim();
        if (nombre.length() > 50) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar los 50 caracteres."
            );
        }
        // Validar la descripción, que es opcional.
        String descripcion = categoria.getDescripcion();
        if (descripcion != null) {
            descripcion = descripcion.trim();

            if (descripcion.length() > 255) {
                throw new IllegalArgumentException(
                        "La descripción no puede superar los 255 caracteres."
                );
            }
        }
        // Comprobar que el nombre no esté repetido en la empresa.
        boolean categoriaExiste;
        if (categoria.getId() == null) {
            categoriaExiste =
                    categoriaRepository.existsByEmpresa_IdAndNombre(
                            empresaId, nombre
                    );
        } else {
            categoriaExiste =
                    categoriaRepository.existsByEmpresa_IdAndNombreAndIdNot(
                            empresaId, nombre, categoria.getId()
                    );
        }
        if (categoriaExiste) {
            throw new IllegalArgumentException(
                    "Ya existe una categoría con ese nombre en la empresa."
            );
        }

        // Copiar únicamente los datos que se pueden modificar.
        categoriaGuardar.setEmpresa(empresa);
        categoriaGuardar.setNombre(nombre);
        categoriaGuardar.setDescripcion(descripcion);
        categoriaRepository.save(categoriaGuardar);
    }

    // Eliminar una categoría.
    @Transactional
    public void delete(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "Debe indicar la categoría que desea eliminar."
            );
        }
        Categoria categoria = categoriaRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría con ID " + id + " no existe."
                ));

        try {
            categoriaRepository.delete(categoria);
            categoriaRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar la categoría "
                    + "porque tiene productos asociados.",
                    e
            );
        }
    }
}