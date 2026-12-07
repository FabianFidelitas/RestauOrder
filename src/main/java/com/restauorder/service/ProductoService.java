package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;
import static com.restauorder.service.Validaciones.limpiarTexto;

import com.restauorder.domain.Categoria;
import com.restauorder.domain.Empresa;
import com.restauorder.domain.Producto;
import com.restauorder.repository.CategoriaRepository;
import com.restauorder.repository.EmpresaRepository;
import com.restauorder.repository.ProductoRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final EmpresaRepository empresaRepository;
    private final CategoriaRepository categoriaRepository;
    private final Validator validator;
    private final EmpresaService empresaContext;
    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public byte[] obtenerImagen(Integer id) {
        return jdbc.query("SELECT imagen FROM producto WHERE id=? AND empresa_id=? AND imagen IS NOT NULL",
                rs -> rs.next() ? rs.getBytes(1) : null, id, empresaContext.getEmpresaIdActual());
    }


    @Transactional(readOnly = true)
    public List<Producto> getProductos(boolean activo) {
        Integer empresaId = empresaContext.getEmpresaIdActual();
        return activo ? productoRepository.findByEmpresa_IdAndActivoTrue(empresaId)
                : productoRepository.findByEmpresa_Id(empresaId);
    }

    @Transactional(readOnly = true)
    public Optional<Producto> getProducto(Integer id) {
        validarId(id);
        return productoRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual());
    }

    @Transactional(readOnly = true)
    public List<Producto> getProductosPorEmpresa(Integer empresaId) {
        validarId(empresaId);
        empresaContext.validarEmpresa(empresaId);
        return productoRepository.findByEmpresa_Id(empresaId);
    }

    @Transactional(readOnly = true)
    public List<Producto> getProductosActivosPorEmpresa(
            Integer empresaId) {

        validarId(empresaId);
        empresaContext.validarEmpresa(empresaId);
        return productoRepository.findByEmpresa_IdAndActivoTrue(empresaId);
    }

    @Transactional(readOnly = true)
    public List<Producto> getProductosPorCategoria(Integer categoriaId) {
        validarId(categoriaId);

        return productoRepository.findByEmpresa_Id(empresaContext.getEmpresaIdActual()).stream()
                .filter(p -> p.getCategoria() != null && categoriaId.equals(p.getCategoria().getId())).toList();
    }

    @Transactional(readOnly = true)
    public List<Producto> getProductosActivosPorCategoria(
            Integer categoriaId) {

        validarId(categoriaId);

        return productoRepository.findByEmpresa_IdAndActivoTrue(empresaContext.getEmpresaIdActual()).stream()
                .filter(p -> p.getCategoria() != null && categoriaId.equals(p.getCategoria().getId())).toList();
    }

    @Transactional
    public void save(Producto producto) {
        save(producto, null);
    }

    @Transactional
    public void save(Producto producto, byte[] imagen) {

        if (producto == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del producto."
            );
        }

        Producto productoGuardar;

        if (producto.getId() == null) {
            productoGuardar = new Producto();
        } else {
            validarId(producto.getId());

            productoGuardar = productoRepository
                    .findByIdAndEmpresa_Id(producto.getId(), empresaContext.getEmpresaIdActual())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El producto que desea modificar no existe."
                    ));
        }

        if (producto.getCategoria() == null
                || producto.getCategoria().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una categoría para el producto."
            );
        }

        Integer empresaId = empresaContext.getEmpresaIdActual();
        if (producto.getEmpresa() != null && !empresaId.equals(producto.getEmpresa().getId())) {
            throw new IllegalArgumentException("La empresa activa cambió. Vuelva a abrir el formulario.");
        }
        Integer categoriaId = producto.getCategoria().getId();

        validarId(empresaId);
        validarId(categoriaId);

        Empresa empresa = empresaRepository.findByIdAndActivaTrue(empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La empresa seleccionada no existe."
                ));

        Categoria categoria = categoriaRepository.findByIdAndEmpresa_Id(categoriaId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría seleccionada no existe."
                ));

        if (!Objects.equals(
                empresa.getId(),
                categoria.getEmpresa().getId())) {
            throw new IllegalArgumentException(
                    "La categoría seleccionada no pertenece "
                    + "a la empresa del producto."
            );
        }

        if (productoGuardar.getId() != null
                && !Objects.equals(
                        productoGuardar.getEmpresa().getId(),
                        empresaId)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar la empresa "
                    + "de un producto existente."
            );
        }

        String nombre = limpiarTexto(producto.getNombre());
        String descripcion = limpiarTexto(producto.getDescripcion());

        Producto datos = new Producto();

        datos.setEmpresa(empresa);
        datos.setCategoria(categoria);
        datos.setNombre(nombre);
        datos.setDescripcion(descripcion);
        datos.setPrecio(producto.getPrecio());
        datos.setImpuestoPct(producto.getImpuestoPct());
        datos.setActivo(producto.isActivo());

        Set<ConstraintViolation<Producto>> errores =
                validator.validate(datos);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        productoGuardar.setEmpresa(empresa);
        productoGuardar.setCategoria(categoria);
        productoGuardar.setNombre(nombre);
        productoGuardar.setDescripcion(descripcion);
        productoGuardar.setPrecio(producto.getPrecio());
        productoGuardar.setImpuestoPct(producto.getImpuestoPct());
        productoGuardar.setActivo(producto.isActivo());

        try {
            productoRepository.saveAndFlush(productoGuardar);
            if (imagen != null) {
                productoRepository.guardarImagen(productoGuardar.getId(), empresaId, imagen);
            }

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar el producto. "
                    + "Verifique que el nombre no esté repetido "
                    + "en la empresa y que los datos sean válidos.",
                    e
            );
        }
    }

    @Transactional
    public void delete(Integer id) {

        validarId(id);

        Producto producto = productoRepository.findByIdAndEmpresa_Id(id, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El producto con ID " + id + " no existe."
                ));

        try {
            productoRepository.delete(producto);
            productoRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el producto porque tiene "
                    + "inventarios, compras o pedidos asociados. "
                    + "Puede desactivarlo en lugar de eliminarlo.",
                    e
            );
        }
    }
}
