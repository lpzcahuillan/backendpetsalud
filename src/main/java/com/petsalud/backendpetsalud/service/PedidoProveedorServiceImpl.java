package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.repository.PedidoProveedorRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio encargado de automatizar la generacion y recepcion de ordenes
 * de reposicion a proveedores cuando el inventario desciende bajo el umbral minimo.
 */
@Service
public class PedidoProveedorServiceImpl implements PedidoProveedorService {

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_ENVIADO = "ENVIADO";
    public static final String ESTADO_RECIBIDO = "RECIBIDO";
    public static final String ESTADO_CANCELADO = "CANCELADO";

    public static final int UMBRAL_MINIMO_DEFECTO = 5;
    private static final String PROVEEDOR_DEFECTO = "Distribuidora Veterinaria PetSalud";
    private static final String SUCURSAL_DEFECTO = "Casa Matriz Santiago";

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            ESTADO_PENDIENTE,
            ESTADO_ENVIADO,
            ESTADO_RECIBIDO,
            ESTADO_CANCELADO
    );

    private static final List<String> ESTADOS_ACTIVOS = List.of(
            ESTADO_PENDIENTE,
            ESTADO_ENVIADO
    );

    private final PedidoProveedorRepository pedidoProveedorRepository;
    private final ProductoRepository productoRepository;

    @Autowired
    public PedidoProveedorServiceImpl(
            PedidoProveedorRepository pedidoProveedorRepository,
            ProductoRepository productoRepository) {
        this.pedidoProveedorRepository = pedidoProveedorRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional
    public Optional<PedidoProveedor> verificarYGenerarPedidoAutomatico(Producto producto) {
        if (producto == null || producto.getId() == null || producto.getStock() == null) {
            return Optional.empty();
        }

        int umbral = (producto.getUmbralMinimo() != null && producto.getUmbralMinimo() > 0)
                ? producto.getUmbralMinimo()
                : UMBRAL_MINIMO_DEFECTO;

        if (producto.getStock() >= umbral) {
            return Optional.empty();
        }

        // Evita duplicar ordenes de reposicion si ya existe una orden activa para el mismo producto
        if (pedidoProveedorRepository.existsByProductoIdAndEstadoIn(producto.getId(), ESTADOS_ACTIVOS)) {
            return Optional.empty();
        }

        int cantidadSolicitada = Math.max((umbral * 3) - producto.getStock(), 10);
        String proveedor = (producto.getProveedor() != null && !producto.getProveedor().isBlank())
                ? producto.getProveedor().trim()
                : PROVEEDOR_DEFECTO;
        String sucursal = (producto.getSucursal() != null && !producto.getSucursal().isBlank())
                ? producto.getSucursal().trim()
                : SUCURSAL_DEFECTO;

        PedidoProveedor pedido = PedidoProveedor.builder()
                .productoId(producto.getId())
                .productoNombre(producto.getNombre())
                .categoria(producto.getCategoria())
                .sucursal(sucursal)
                .proveedor(proveedor)
                .stockAlMomento(producto.getStock())
                .umbralMinimo(umbral)
                .cantidadSolicitada(cantidadSolicitada)
                .estado(ESTADO_PENDIENTE)
                .fechaSolicitud(LocalDateTime.now())
                .build();

        return Optional.of(pedidoProveedorRepository.save(pedido));
    }

    @Override
    @Transactional
    public List<PedidoProveedor> verificarStockYGenerarPedidos() {
        List<PedidoProveedor> generados = new ArrayList<>();
        for (Producto producto : productoRepository.findAll()) {
            verificarYGenerarPedidoAutomatico(producto).ifPresent(generados::add);
        }
        return generados;
    }

    @Override
    public List<PedidoProveedor> listarTodos() {
        return pedidoProveedorRepository.findAll();
    }

    @Override
    public Optional<PedidoProveedor> obtenerPorId(Long id) {
        return pedidoProveedorRepository.findById(id);
    }

    @Override
    public List<PedidoProveedor> listarPorEstado(String estado) {
        if (estado == null || !ESTADOS_VALIDOS.contains(estado.toUpperCase())) {
            throw new IllegalArgumentException(
                    "Estado invalido. Valores permitidos: PENDIENTE, ENVIADO, RECIBIDO, CANCELADO");
        }
        return pedidoProveedorRepository.findByEstado(estado.toUpperCase());
    }

    @Override
    @Transactional
    public PedidoProveedor actualizarEstado(Long id, String nuevoEstado) {
        if (nuevoEstado == null || !ESTADOS_VALIDOS.contains(nuevoEstado.toUpperCase())) {
            throw new IllegalArgumentException(
                    "Estado invalido. Valores permitidos: PENDIENTE, ENVIADO, RECIBIDO, CANCELADO");
        }

        String estadoNormalizado = nuevoEstado.toUpperCase();
        if (ESTADO_RECIBIDO.equals(estadoNormalizado)) {
            return recibirPedido(id);
        }

        PedidoProveedor pedido = pedidoProveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido a proveedor no encontrado"));

        if (ESTADO_RECIBIDO.equals(pedido.getEstado()) || ESTADO_CANCELADO.equals(pedido.getEstado())) {
            throw new IllegalArgumentException(
                    "No se puede modificar un pedido en estado " + pedido.getEstado());
        }

        pedido.setEstado(estadoNormalizado);
        return pedidoProveedorRepository.save(pedido);
    }

    @Override
    @Transactional
    public PedidoProveedor recibirPedido(Long id) {
        PedidoProveedor pedido = pedidoProveedorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido a proveedor no encontrado"));

        if (ESTADO_RECIBIDO.equals(pedido.getEstado()) || ESTADO_CANCELADO.equals(pedido.getEstado())) {
            throw new IllegalArgumentException(
                    "No se puede recibir un pedido en estado " + pedido.getEstado());
        }

        // Reponer automaticamente el stock del producto al confirmar la recepcion
        if (pedido.getProductoId() != null) {
            productoRepository.findById(pedido.getProductoId()).ifPresent(producto -> {
                int stockActual = producto.getStock() != null ? producto.getStock() : 0;
                producto.setStock(stockActual + pedido.getCantidadSolicitada());
                productoRepository.save(producto);
            });
        }

        pedido.setEstado(ESTADO_RECIBIDO);
        pedido.setFechaRecepcion(LocalDateTime.now());
        return pedidoProveedorRepository.save(pedido);
    }
}
