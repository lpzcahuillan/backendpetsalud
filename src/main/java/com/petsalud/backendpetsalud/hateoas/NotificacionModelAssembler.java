package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.entity.Notificacion;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Notificacion.
 * Expone navegacion hacia el usuario destinatario, bandejas y accion dinamica marcar-leida.
 */
@Component
public class NotificacionModelAssembler
        implements RepresentationModelAssembler<Notificacion, EntityModel<Notificacion>> {

    @Override
    public EntityModel<Notificacion> toModel(Notificacion notificacion) {
        EntityModel<Notificacion> model = EntityModel.of(notificacion);

        if (notificacion.getId() != null) {
            model.add(linkTo(methodOn(NotificacionController.class)
                    .obtenerNotificacionPorId(notificacion.getId())).withSelfRel());
        }

        if (notificacion.getUsuario() != null && notificacion.getUsuario().getId() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId))
                    .withRel("usuario"));
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId))
                    .withRel("notificaciones-usuario"));
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId))
                    .withRel("no-leidas"));
        }

        if (notificacion.getId() != null && !Boolean.TRUE.equals(notificacion.getLeida())) {
            model.add(linkTo(methodOn(NotificacionController.class).marcarComoLeida(notificacion.getId()))
                    .withRel("marcar-leida"));
        }

        if (notificacion.getId() != null) {
            model.add(linkTo(methodOn(NotificacionController.class).eliminarNotificacion(notificacion.getId()))
                    .withRel("eliminar"));
        }

        return model;
    }

    public CollectionModel<EntityModel<Notificacion>> toCollectionModel(
            List<Notificacion> notificaciones, Link selfLink) {
        List<EntityModel<Notificacion>> modelos = notificaciones.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
