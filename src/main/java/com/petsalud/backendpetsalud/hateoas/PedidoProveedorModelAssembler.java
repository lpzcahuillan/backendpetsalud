package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.PedidoProveedorController;
import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.service.PedidoProveedorServiceImpl;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para ordenes automaticas de reposicion a proveedores.
 * Expone transiciones dinamicas segun el estado del pedido y enlace al producto asociado.
 */
@Component
public class PedidoProveedorModelAssembler
        implements RepresentationModelAssembler<PedidoProveedor, EntityModel<PedidoProveedor>> {

    @Override
    public EntityModel<PedidoProveedor> toModel(PedidoProveedor pedido) {
        EntityModel<PedidoProveedor> model = EntityModel.of(pedido);

        if (pedido.getId() != null) {
            model.add(linkTo(methodOn(PedidoProveedorController.class).obtenerPorId(pedido.getId()))
                    .withSelfRel());
        }
        model.add(linkTo(methodOn(PedidoProveedorController.class).listarTodos()).withRel("pedidos"));

        if (pedido.getProductoId() != null) {
            model.add(linkTo(methodOn(ProductoController.class).obtenerProductoPorId(pedido.getProductoId()))
                    .withRel("producto"));
        }

        boolean activo = PedidoProveedorServiceImpl.ESTADO_PENDIENTE.equals(pedido.getEstado())
                || PedidoProveedorServiceImpl.ESTADO_ENVIADO.equals(pedido.getEstado());
        if (pedido.getId() != null && activo) {
            model.add(linkTo(methodOn(PedidoProveedorController.class).recibirPedido(pedido.getId()))
                    .withRel("recibir"));
            model.add(linkTo(methodOn(PedidoProveedorController.class)
                    .actualizarEstado(pedido.getId(), PedidoProveedorServiceImpl.ESTADO_CANCELADO))
                    .withRel("cancelar"));
        }

        return model;
    }

    public CollectionModel<EntityModel<PedidoProveedor>> toCollectionModel(
            List<PedidoProveedor> pedidos, Link selfLink) {
        List<EntityModel<PedidoProveedor>> modelos = pedidos.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
