package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.hateoas.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.service.RecompensaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
@RequestMapping("/api/recompensas")
@ApiSecuredResponses
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @Autowired
    private RecompensaModelAssembler recompensaModelAssembler;

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarTodasLasRecompensas() {
        List<Recompensa> recompensas = recompensaService.listarTodasLasRecompensas();
        return ResponseEntity.ok(recompensaModelAssembler.toCollectionModel(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarTodasLasRecompensas()).withSelfRel()
        ));
    }

    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Registra los puntos de recompensa de un usuario con el ID del usuario y cantidad de recompensa")
    @ApiResponse(responseCode = "200", description = "Recompensa sumada al usuario")
    @ApiResponse(responseCode = "404", description = "Usuario no existe", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @PathVariable Long usuarioId,
            @RequestBody Recompensa recompensa) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, recompensa);
        return ResponseEntity.ok(recompensaModelAssembler.toModel(nuevaRecompensa));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener los puntos de recompensa por su ID")
    @ApiResponse(responseCode = "200", description = "Recompensa encontrada")
    @ApiResponse(responseCode = "404", description = "Recompensa no existe", content = @Content)
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(@PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(recompensaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Obtiene todas las recompensa obtenidad por el usuario a traves de su ID")
    @ApiResponse(responseCode = "200", description = "Lista de recompensa para el usuario encontradas")
    @ApiResponse(responseCode = "404", description = "Usuario no existe", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @PathVariable Long usuarioId) {
        List<Recompensa> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId);
        return ResponseEntity.ok(recompensaModelAssembler.toCollectionModel(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel()
        ));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina la recompensa por su ID")
    @ApiResponse(responseCode = "204", description = "Venta eliminada")
    @ApiResponse(responseCode = "404", description = "Recompensa no existe", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarRecompensa(@PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}
