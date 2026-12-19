package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PedidoProveedorRepository extends JpaRepository<PedidoProveedor, Long> {
    List<PedidoProveedor> findByEstado(String estado);
    List<PedidoProveedor> findByProductoId(Long productoId);
    boolean existsByProductoIdAndEstadoIn(Long productoId, Collection<String> estados);
}
