package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.Producto;

import java.util.List;
import java.util.Optional;

public interface PedidoProveedorService {
    Optional<PedidoProveedor> verificarYGenerarPedidoAutomatico(Producto producto);
    List<PedidoProveedor> verificarStockYGenerarPedidos();
    List<PedidoProveedor> listarTodos();
    Optional<PedidoProveedor> obtenerPorId(Long id);
    List<PedidoProveedor> listarPorEstado(String estado);
    PedidoProveedor actualizarEstado(Long id, String nuevoEstado);
    PedidoProveedor recibirPedido(Long id);
}
