package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Usuario.
 * Conecta cada perfil con sus mascotas, compras, recompensas y notificaciones.
 */
@Component
public class UsuarioModelAssembler implements RepresentationModelAssembler<Usuario, EntityModel<Usuario>> {

    @Override
    public EntityModel<Usuario> toModel(Usuario usuario) {
        EntityModel<Usuario> model = EntityModel.of(usuario);

        if (usuario.getId() != null) {
            Long id = usuario.getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(id)).withSelfRel());
            model.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id))
                    .withRel("mascotas"));
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(id))
                    .withRel("ventas"));
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(id))
                    .withRel("recompensas"));
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(id))
                    .withRel("notificaciones"));
            model.add(linkTo(methodOn(UsuarioController.class).eliminarUsuario(id))
                    .withRel("eliminar"));
        }

        model.add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel("usuarios"));
        return model;
    }

    public CollectionModel<EntityModel<Usuario>> toCollectionModel(List<Usuario> usuarios, Link selfLink) {
        List<EntityModel<Usuario>> modelos = usuarios.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
