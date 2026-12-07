package com.restauorder.service;

import com.restauorder.domain.Categoria;
import com.restauorder.domain.Producto;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.InventarioRepository;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MenuService {
    private final CategoriaService categorias;
    private final ProductoService productos;
    private final InventarioRepository inventario;

    public record Catalogo(List<Categoria> categorias, List<Producto> productos,
                           Map<Integer, Integer> existencias) {}

    @Transactional(readOnly = true)
    public Catalogo obtenerCatalogo(Sucursal sucursal) {
        if (sucursal == null) {
            return new Catalogo(List.of(), List.of(), Map.of());
        }
        Integer empresaId = sucursal.getEmpresa().getId();
        var existencias = inventario.disponiblesParaPedido(sucursal.getId(), 0);
        return new Catalogo(categorias.getCategoriasPorEmpresa(empresaId),
                productos.getProductosActivosPorEmpresa(empresaId), existencias);
    }
}
