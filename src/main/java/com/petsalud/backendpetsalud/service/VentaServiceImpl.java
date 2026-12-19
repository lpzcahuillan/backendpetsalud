package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VentaServiceImpl implements VentaService {

    private final VentaRepository ventaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final PedidoProveedorService pedidoProveedorService;
    private final RecompensaService recompensaService;

    @Autowired
    public VentaServiceImpl(
            VentaRepository ventaRepository,
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            PedidoProveedorService pedidoProveedorService,
            RecompensaService recompensaService) {
        this.ventaRepository = ventaRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.pedidoProveedorService = pedidoProveedorService;
        this.recompensaService = recompensaService;
    }

    @Override
    @Transactional
    public Venta realizarVenta(Long usuarioId, List<Long> productosIds) {
        if (productosIds == null || productosIds.isEmpty()) {
            throw new IllegalArgumentException("Debe incluir al menos un producto para realizar la venta");
        }
        if (productosIds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("La lista de productos contiene identificadores invalidos");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        // Agrupar cantidades solicitadas por ID de producto (soporta IDs repetidos en una misma venta)
        Map<Long, Integer> cantidadesPorProducto = new LinkedHashMap<>();
        for (Long productoId : productosIds) {
            cantidadesPorProducto.merge(productoId, 1, Integer::sum);
        }

        List<Producto> productosEncontrados = productoRepository.findAllById(cantidadesPorProducto.keySet());
        if (productosEncontrados.size() != cantidadesPorProducto.size()) {
            throw new IllegalArgumentException("Algunos productos no fueron encontrados");
        }

        Map<Long, Producto> productosPorId = productosEncontrados.stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        // Validar stock y precios de TODOS los productos antes de descontar inventario (fail-fast)
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : cantidadesPorProducto.entrySet()) {
            Producto producto = productosPorId.get(entry.getKey());
            int cantidadSolicitada = entry.getValue();

            if (producto.getStock() == null || producto.getStock() < cantidadSolicitada) {
                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre() + " no tiene stock suficiente");
            }
            if (producto.getPrecio() == null || producto.getPrecio().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre() + " tiene un precio invalido");
            }

            total = total.add(producto.getPrecio().multiply(BigDecimal.valueOf(cantidadSolicitada)));
        }

        // Descontar stock solo una vez validadas todas las lineas de la venta y verificar reposicion automatica
        for (Map.Entry<Long, Integer> entry : cantidadesPorProducto.entrySet()) {
            Producto producto = productosPorId.get(entry.getKey());
            producto.setStock(producto.getStock() - entry.getValue());
            productoRepository.save(producto);
            if (pedidoProveedorService != null) {
                pedidoProveedorService.verificarYGenerarPedidoAutomatico(producto);
            }
        }

        List<Producto> productosVendidos = new ArrayList<>();
        for (Long productoId : productosIds) {
            productosVendidos.add(productosPorId.get(productoId));
        }

        Venta venta = Venta.builder()
                .usuario(usuario)
                .productos(productosVendidos)
                .total(total)
                .fecha(LocalDateTime.now())
                .build();

        Venta ventaGuardada = ventaRepository.save(venta);

        // Acumular puntos de fidelizacion automaticamente para el cliente comprador
        if (recompensaService != null && ventaGuardada != null) {
            recompensaService.acumularPuntosPorCompra(usuario, total, ventaGuardada.getId());
        }

        return ventaGuardada;
    }

    @Override
    public Optional<Venta> obtenerVentaPorId(Long id) {
        return ventaRepository.findById(id);
    }

    @Override
    public List<Venta> listarVentasPorUsuario(Long usuarioId) {
        return ventaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Venta> listarTodasLasVentas() {
        return ventaRepository.findAll();
    }
}
