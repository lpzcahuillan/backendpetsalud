package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.hateoas.NotificacionModelAssembler;
import com.petsalud.backendpetsalud.service.NotificacionService;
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

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Gestión de notificaciones para usuarios")
@ApiSecuredResponses
public class NotificacionController {

    private final NotificacionService notificacionService;
    private final NotificacionModelAssembler notificacionModelAssembler;

    @Autowired
    public NotificacionController(
            NotificacionService notificacionService,
            NotificacionModelAssembler notificacionModelAssembler) {
        this.notificacionService = notificacionService;
        this.notificacionModelAssembler = notificacionModelAssembler;
    }

    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Enviar una notificación a un usuario por su ID")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(value = "{\"mensaje\":\"Recordatorio de control veterinario\",\"tipo\":\"Recordatorio\"}")
            )
    )
    @ApiResponse(responseCode = "200", description = "Notificación enviada")
    @ApiResponse(responseCode = "400", description = "Usuario no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Notificacion>> enviarNotificacion(
            @PathVariable Long usuarioId,
            @RequestBody Notificacion notificacion) {
        Notificacion nuevaNotificacion = notificacionService.enviarNotificacion(usuarioId, notificacion);
        return ResponseEntity.ok(notificacionModelAssembler.toModel(nuevaNotificacion));
    }

    @PostMapping("/campana")
    @Operation(
            summary = "Enviar una campaña de notificaciones a todos los clientes",
            description = "Crea y envía una notificación con el tipo y mensaje indicados a cada usuario con rol CLIENTE."
    )
    @ApiResponse(responseCode = "200", description = "Campaña enviada a los clientes")
    @ApiResponse(responseCode = "400", description = "El mensaje de la campaña es obligatorio", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> enviarCampanaAClientes(
            @RequestBody Notificacion campana) {
        List<Notificacion> enviadas = notificacionService.enviarCampanaAClientes(
                campana != null ? campana.getTipo() : null,
                campana != null ? campana.getMensaje() : null
        );
        return ResponseEntity.ok(notificacionModelAssembler.toCollectionModel(
                enviadas,
                linkTo(methodOn(NotificacionController.class).enviarCampanaAClientes(campana)).withSelfRel()
        ));
    }

    @PostMapping("/recordatorios/citas-proximas")
    @Operation(
            summary = "Generar recordatorios para citas próximas",
            description = "Busca las citas agendadas dentro de las próximas horas indicadas y crea un recordatorio para cada propietario."
    )
    @ApiResponse(responseCode = "200", description = "Recordatorios generados correctamente")
    @ApiResponse(responseCode = "400", description = "Las horas de anticipación deben ser mayores a cero", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> generarRecordatoriosCitasProximas(
            @RequestParam(defaultValue = "48") int horasAnticipacion) {
        List<Notificacion> recordatorios = notificacionService.generarRecordatoriosCitasProximas(horasAnticipacion);
        return ResponseEntity.ok(notificacionModelAssembler.toCollectionModel(
                recordatorios,
                linkTo(methodOn(NotificacionController.class).generarRecordatoriosCitasProximas(horasAnticipacion))
                        .withSelfRel()
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una notificación por su ID")
    @ApiResponse(responseCode = "200", description = "Notificación encontrada")
    @ApiResponse(responseCode = "404", description = "Notificación no existe", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeNotificacion(authentication, #id))")
    public ResponseEntity<EntityModel<Notificacion>> obtenerNotificacionPorId(@PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id)
                .map(notificacionModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar las notificaciones de un usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Listado de notificaciones del usuario")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesPorUsuario(
            @PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId);
        return ResponseEntity.ok(notificacionModelAssembler.toCollectionModel(
                notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withSelfRel()
        ));
    }

    @GetMapping("/usuario/{usuarioId}/no-leidas")
    @Operation(summary = "Listar las notificaciones no leídas de un usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Listado de notificaciones no leídas")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesNoLeidas(
            @PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId);
        return ResponseEntity.ok(notificacionModelAssembler.toCollectionModel(
                notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withSelfRel()
        ));
    }

    @PutMapping("/{id}/leida")
    @Operation(summary = "Marcar una notificación como leída por su ID")
    @ApiResponse(responseCode = "204", description = "Notificación marcada como leída")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeNotificacion(authentication, #id))")
    public ResponseEntity<Void> marcarComoLeida(@PathVariable Long id) {
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una notificación por su ID")
    @ApiResponse(responseCode = "204", description = "Notificación eliminada")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarNotificacion(@PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }
}
