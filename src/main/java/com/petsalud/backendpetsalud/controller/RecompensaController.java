package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.hateoas.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.service.RecompensaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Gestión de puntos de recompensa")
@ApiSecuredResponses
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @Autowired
    private RecompensaModelAssembler recompensaModelAssembler;

    @GetMapping
    @Operation(summary = "Listar todas las recompensas registradas")
    @ApiResponse(responseCode = "200", description = "Listado completo de recompensas")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarTodasLasRecompensas() {
        List<Recompensa> recompensas = recompensaService.listarTodasLasRecompensas();
        return ResponseEntity.ok(recompensaModelAssembler.toCollectionModel(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarTodasLasRecompensas()).withSelfRel()
        ));
    }

    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Registrar puntos de recompensa para un usuario por su ID")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(value = "{\"puntos\":150,\"descripcion\":\"Bonificación por compra en tienda\"}")
            )
    )
    @ApiResponse(responseCode = "200", description = "Recompensa sumada al usuario")
    @ApiResponse(responseCode = "400", description = "Usuario no encontrado", content = @Content)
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
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeRecompensa(authentication, #id))")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(@PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(recompensaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Obtener todas las recompensas obtenidas por un usuario según su ID")
    @ApiResponse(responseCode = "200", description = "Listado de recompensas del usuario")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @PathVariable Long usuarioId) {
        List<Recompensa> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId);
        return ResponseEntity.ok(recompensaModelAssembler.toCollectionModel(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel()
        ));
    }

    @GetMapping("/usuario/{usuarioId}/saldo")
    @Operation(summary = "Obtiene el saldo de puntos de recompensa del usuario pasado por ID")
    @ApiResponse(responseCode = "200", description = "Puntos acumulados del usuario")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<Map<String, Object>> obtenerSaldoPuntos(@PathVariable Long usuarioId) {
        int saldo = recompensaService.obtenerSaldoPuntosPorUsuario(usuarioId);
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("usuarioId", usuarioId);
        respuesta.put("puntosDisponibles", saldo);
        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/usuario/{usuarioId}/canjear")
    @Operation(summary = "Actualiza los puntos de recompensa acumulados por el usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Puntos de recompensa actualizados")
    @ApiResponse(responseCode = "400", description = "Usuario no encontrado")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<EntityModel<Recompensa>> canjearPuntos(
            @PathVariable Long usuarioId,
            @RequestParam Integer puntos,
            @RequestParam(required = false) String descripcion) {
        Recompensa canje = recompensaService.canjearPuntos(usuarioId, puntos, descripcion);
        return ResponseEntity.ok(recompensaModelAssembler.toModel(canje));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una recompensa por su ID")
    @ApiResponse(responseCode = "204", description = "Recompensa eliminada")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarRecompensa(@PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}
