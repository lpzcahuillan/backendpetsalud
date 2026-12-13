package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.hateoas.ProductoModelAssembler;
import com.petsalud.backendpetsalud.service.ProductoService;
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

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Gestión de productos")
@ApiSecuredResponses
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    @Autowired
    private ProductoModelAssembler productoModelAssembler;

    @PostMapping
    @Operation(summary = "Registrar un producto")
    @ApiResponse(responseCode = "200", description = "Producto registrada")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Producto>> agregarProducto(@RequestBody Producto producto) {
        Producto nuevoProducto = productoService.agregarProducto(producto);
        return ResponseEntity.ok(productoModelAssembler.toModel(nuevoProducto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene el producto buscado por su ID")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "404", description = "Producto no existe", content = @Content)
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(@PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(productoModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualia el producto con su ID de registro")
    @ApiResponse(responseCode = "200", description = "Producto actualizado")
    @ApiResponse(responseCode = "404", description = "Producto no existe", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(
            @PathVariable Long id,
            @RequestBody Producto producto) {
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(productoModelAssembler.toModel(productoActualizado));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Borra el producto buscando por su ID")
    @ApiResponse(responseCode = "204", description = "Producto borrado")
    @ApiResponse(responseCode = "404", description = "Producto no existe", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Lista todos los productos registrados")
    @ApiResponse(responseCode = "200", description = "Lista de productos encontrados")
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        List<Producto> productos = productoService.listarProductos();
        return ResponseEntity.ok(productoModelAssembler.toCollectionModel(
                productos,
                linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel()
        ));
    }

    @GetMapping("/categoria")
    @Operation(summary = "Obtiene los productos por la categoría a la que pertenecen - CATEGORIAS AUN NO DEFINIDAS")
    @ApiResponse(responseCode = "200", description = "Lista de productos para categoría escogida")
    @ApiResponse(responseCode = "404", description = "Mascota no existe", content = @Content)
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
            @RequestParam String categoria) {
        List<Producto> productos = productoService.listarProductosPorCategoria(categoria);
        return ResponseEntity.ok(productoModelAssembler.toCollectionModel(
                productos,
                linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel()
        ));
    }

    @GetMapping("/stock-bajo")
    @Operation(summary = "Obtiene los productos con un stock menos al pasado como parametro")
    @ApiResponse(responseCode = "200", description = "Lista de productos encontrado")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(
            @RequestParam Integer cantidad) {
        List<Producto> productos = productoService.listarProductosConStockBajo(cantidad);
        return ResponseEntity.ok(productoModelAssembler.toCollectionModel(
                productos,
                linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel()
        ));
    }
}
