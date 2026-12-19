package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.entity.Producto;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Producto.
 * Agrega enlaces hacia el propio producto, el catalogo completo, el filtro por categoria,
 * alertas de stock bajo y eliminacion.
 */
@Component
public class ProductoModelAssembler implements RepresentationModelAssembler<Producto, EntityModel<Producto>> {

    @Override
    public EntityModel<Producto> toModel(Producto producto) {
        EntityModel<Producto> model = EntityModel.of(producto);

        if (producto.getId() != null) {
            model.add(linkTo(methodOn(ProductoController.class).obtenerProductoPorId(producto.getId())).withSelfRel());
        }
        model.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));

        if (producto.getCategoria() != null && !producto.getCategoria().isBlank()) {
            model.add(linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(producto.getCategoria()))
                    .withRel("categoria"));
        }

        if (producto.getSucursal() != null && !producto.getSucursal().isBlank()) {
            model.add(linkTo(methodOn(ProductoController.class).listarProductosPorSucursal(producto.getSucursal()))
                    .withRel("sucursal"));
        }

        model.add(linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(5)).withRel("stock-bajo"));

        if (producto.getId() != null) {
            model.add(linkTo(methodOn(ProductoController.class).eliminarProducto(producto.getId())).withRel("eliminar"));
        }

        return model;
    }

    public CollectionModel<EntityModel<Producto>> toCollectionModel(List<Producto> productos, Link selfLink) {
        List<EntityModel<Producto>> modelos = productos.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
