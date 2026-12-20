package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.hateoas.PedidoProveedorModelAssembler;
import com.petsalud.backendpetsalud.service.PedidoProveedorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Pedidos Proveedor", description = "Gestión de pedidos a proveedores - Stock y estado")
@ApiSecuredResponses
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
    @Operation(summary = "Obtener listado de todos los pedidos con los proveedores de productos")
    @ApiResponse(responseCode = "200", description = "Lista de pedidos encontrada")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listarTodos() {
        List<PedidoProveedor> pedidos = pedidoProveedorService.listarTodos();
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toCollectionModel(
                pedidos,
                linkTo(methodOn(PedidoProveedorController.class).listarTodos()).withSelfRel()
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener el pedido a partir del ID del pedido")
    @ApiResponse(responseCode = "200", description = "Pedido encontrado")
    @ApiResponse(responseCode = "404", description = "Pedido no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<PedidoProveedor>> obtenerPorId(@PathVariable Long id) {
        return pedidoProveedorService.obtenerPorId(id)
                .map(pedidoProveedorModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/estado/{estado}")
    @Operation(summary = "Obtener listado de pedidos a partir del estado en el que se encuentran")
    @ApiResponse(responseCode = "200", description = "Lista de pedidos encontrada")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listarPorEstado(@PathVariable String estado) {
        List<PedidoProveedor> pedidos = pedidoProveedorService.listarPorEstado(estado);
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toCollectionModel(
                pedidos,
                linkTo(methodOn(PedidoProveedorController.class).listarPorEstado(estado)).withSelfRel()
        ));
    }

    @PostMapping("/verificar-stock")
    @Operation(summary = "Calcula que el stock este en el umbral correcto, si esta por debajo genera una orden - No duplica ordenes")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> verificarStockYGenerarPedidos() {
        List<PedidoProveedor> generados = pedidoProveedorService.verificarStockYGenerarPedidos();
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toCollectionModel(
                generados,
                linkTo(methodOn(PedidoProveedorController.class).verificarStockYGenerarPedidos()).withSelfRel()
        ));
    }

    @PutMapping("/{id}/recibir")
    @Operation(summary = "Actualiza el estado del pedido al ser recibido")
    @ApiResponse(responseCode = "200", description = "Pedido recibido")
    @ApiResponse(responseCode = "409", description = "Pedido no se puede recibir - Estado incompatible", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<PedidoProveedor>> recibirPedido(@PathVariable Long id) {
        PedidoProveedor recibido = pedidoProveedorService.recibirPedido(id);
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toModel(recibido));
    }

    @PutMapping("/{id}/estado")
    @Operation(summary = "Actualiza el estado del pedido")
    @ApiResponse(responseCode = "200", description = "Pedido actualizado")
    @ApiResponse(responseCode = "404", description = "Pedido no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<PedidoProveedor>> actualizarEstado(
            @PathVariable Long id,
            @RequestParam String estado) {
        PedidoProveedor actualizado = pedidoProveedorService.actualizarEstado(id, estado);
        return ResponseEntity.ok(pedidoProveedorModelAssembler.toModel(actualizado));
    }
}
