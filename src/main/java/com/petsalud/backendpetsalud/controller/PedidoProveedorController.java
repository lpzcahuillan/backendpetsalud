package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.hateoas.PedidoProveedorModelAssembler;
import com.petsalud.backendpetsalud.service.PedidoProveedorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Controlador REST para gestionar y automatizar pedidos de reposicion a proveedores.
 */
@RestController
@RequestMapping("/api/pedidos-proveedor")
public class PedidoProveedorController {

    private final PedidoProveedorService pedidoProveedorService;
    private final PedidoProveedorModelAssembler pedidoProveedorModelAssembler;

    @Autowired
    public PedidoProveedorController(
            PedidoProveedorService pedidoProveedorService,
            PedidoProveedorModelAssembler pedidoProveedorModelAssembler) {
        this.pedidoProveedorService = pedidoProveedorService;
        this.pedidoProveedorModelAssembler = pedidoProveedorModelAssembler;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listarTodos() {
        List<PedidoProveedor> pedidos = pedidoProveedorService.listarTodos();
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toCollectionModel(
                pedidos,
                linkTo(methodOn(PedidoProveedorController.class).listarTodos()).withSelfRel()
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<PedidoProveedor>> obtenerPorId(@PathVariable Long id) {
        return pedidoProveedorService.obtenerPorId(id)
                .map(pedidoProveedorModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/estado/{estado}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listarPorEstado(@PathVariable String estado) {
        List<PedidoProveedor> pedidos = pedidoProveedorService.listarPorEstado(estado);
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toCollectionModel(
                pedidos,
                linkTo(methodOn(PedidoProveedorController.class).listarPorEstado(estado)).withSelfRel()
        ));
    }

    @PostMapping("/verificar-stock")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> verificarStockYGenerarPedidos() {
        List<PedidoProveedor> generados = pedidoProveedorService.verificarStockYGenerarPedidos();
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toCollectionModel(
                generados,
                linkTo(methodOn(PedidoProveedorController.class).verificarStockYGenerarPedidos()).withSelfRel()
        ));
    }

    @PutMapping("/{id}/recibir")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<PedidoProveedor>> recibirPedido(@PathVariable Long id) {
        PedidoProveedor recibido = pedidoProveedorService.recibirPedido(id);
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toModel(recibido));
    }

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<PedidoProveedor>> actualizarEstado(
            @PathVariable Long id,
            @RequestParam String estado) {
        PedidoProveedor actualizado = pedidoProveedorService.actualizarEstado(id, estado);
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toModel(actualizado));
    }
}
