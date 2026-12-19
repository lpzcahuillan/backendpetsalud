package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productoRepository;
    private final PedidoProveedorService pedidoProveedorService;

    @Autowired
    public ProductoServiceImpl(
            ProductoRepository productoRepository,
            PedidoProveedorService pedidoProveedorService) {
        this.productoRepository = productoRepository;
        this.pedidoProveedorService = pedidoProveedorService;
    }

    @Override
    @Transactional
    public Producto agregarProducto(Producto producto) {
        if (producto == null || producto.getNombre() == null || producto.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio");
        }
        if (producto.getPrecio() == null || producto.getPrecio().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio del producto debe ser mayor o igual a cero");
        }
        if (producto.getStock() == null || producto.getStock() < 0) {
            throw new IllegalArgumentException("El stock del producto debe ser mayor o igual a cero");
        }

        // Verificar si el producto ya existe
        Optional<Producto> productoExistente = productoRepository.findByNombre(producto.getNombre().trim());
        if (productoExistente.isPresent()) {
            throw new IllegalArgumentException("El producto ya existe");
        }

        producto.setNombre(producto.getNombre().trim());
        if (producto.getUmbralMinimo() == null || producto.getUmbralMinimo() <= 0) {
            producto.setUmbralMinimo(PedidoProveedorServiceImpl.UMBRAL_MINIMO_DEFECTO);
        }

        Producto guardado = productoRepository.save(producto);
        if (pedidoProveedorService != null) {
            pedidoProveedorService.verificarYGenerarPedidoAutomatico(guardado);
        }
        return guardado;
    }

    @Override
    public Optional<Producto> obtenerProductoPorId(Long id) {
        return productoRepository.findById(id);
    }

    @Override
    @Transactional
    public Producto actualizarProducto(Long id, Producto productoActualizado) {
        if (productoActualizado == null) {
            throw new IllegalArgumentException("Los datos del producto son obligatorios");
        }
        if (productoActualizado.getPrecio() != null
                && productoActualizado.getPrecio().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio del producto debe ser mayor o igual a cero");
        }
        if (productoActualizado.getStock() != null && productoActualizado.getStock() < 0) {
            throw new IllegalArgumentException("El stock del producto debe ser mayor o igual a cero");
        }

        Producto guardado = productoRepository.findById(id).map(producto -> {
            producto.setNombre(productoActualizado.getNombre());
            producto.setDescripcion(productoActualizado.getDescripcion());
            producto.setPrecio(productoActualizado.getPrecio());
            producto.setStock(productoActualizado.getStock());
            producto.setCategoria(productoActualizado.getCategoria());
            if (productoActualizado.getSucursal() != null) {
                producto.setSucursal(productoActualizado.getSucursal());
            }
            if (productoActualizado.getUmbralMinimo() != null && productoActualizado.getUmbralMinimo() > 0) {
                producto.setUmbralMinimo(productoActualizado.getUmbralMinimo());
            }
            if (productoActualizado.getProveedor() != null) {
                producto.setProveedor(productoActualizado.getProveedor());
            }
            return productoRepository.save(producto);
        }).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));

        if (pedidoProveedorService != null) {
            pedidoProveedorService.verificarYGenerarPedidoAutomatico(guardado);
        }
        return guardado;
    }

    @Override
    public void eliminarProducto(Long id) {
        productoRepository.deleteById(id);
    }

    @Override
    public List<Producto> listarProductos() {
        return productoRepository.findAll();
    }

    @Override
    public List<Producto> listarProductosPorCategoria(String categoria) {
        return productoRepository.findByCategoria(categoria);
    }

    @Override
    public List<Producto> listarProductosPorSucursal(String sucursal) {
        if (sucursal == null || sucursal.isBlank()) {
            throw new IllegalArgumentException("La sucursal es obligatoria");
        }
        return productoRepository.findBySucursalIgnoreCase(sucursal.trim());
    }

    @Override
    public List<Producto> listarProductosConStockBajo(Integer cantidad) {
        return productoRepository.findByStockLessThan(cantidad);
    }
}
