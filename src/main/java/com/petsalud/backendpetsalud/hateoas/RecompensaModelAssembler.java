package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Recompensa;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Recompensa.
 * Conecta cada registro de puntos con el cliente beneficiario, sus recompensas,
 * sus compras asociadas y la operacion de eliminacion.
 */
@Component
public class RecompensaModelAssembler implements RepresentationModelAssembler<Recompensa, EntityModel<Recompensa>> {

    @Override
    public EntityModel<Recompensa> toModel(Recompensa recompensa) {
        EntityModel<Recompensa> model = EntityModel.of(recompensa);

        if (recompensa.getId() != null) {
            model.add(linkTo(methodOn(RecompensaController.class).obtenerRecompensaPorId(recompensa.getId()))
                    .withSelfRel());
        }
        model.add(linkTo(methodOn(RecompensaController.class).listarTodasLasRecompensas()).withRel("recompensas"));

        if (recompensa.getUsuario() != null && recompensa.getUsuario().getId() != null) {
            Long usuarioId = recompensa.getUsuario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario"));
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                    .withRel("recompensas-usuario"));
            model.add(linkTo(methodOn(RecompensaController.class).obtenerSaldoPuntos(usuarioId))
                    .withRel("saldo-usuario"));
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId))
                    .withRel("ventas-usuario"));
        }

        if (recompensa.getId() != null) {
            model.add(linkTo(methodOn(RecompensaController.class).eliminarRecompensa(recompensa.getId()))
                    .withRel("eliminar"));
        }

        return model;
    }

    public CollectionModel<EntityModel<Recompensa>> toCollectionModel(List<Recompensa> recompensas, Link selfLink) {
        List<EntityModel<Recompensa>> modelos = recompensas.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
