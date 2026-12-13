package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Gestión de notificaciones para usuarios")
@ApiSecuredResponses
public class NotificacionController {

    @Autowired
    private NotificacionService notificacionService;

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
    public ResponseEntity<Notificacion> enviarNotificacion(@PathVariable Long usuarioId, @RequestBody Notificacion notificacion) {
        Notificacion nuevaNotificacion = notificacionService.enviarNotificacion(usuarioId, notificacion);
        return ResponseEntity.ok(nuevaNotificacion);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una notificación por su ID")
    @ApiResponse(responseCode = "200", description = "Notificación encontrada")
    @ApiResponse(responseCode = "404", description = "Notificación no existe", content = @Content)
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<Notificacion> obtenerNotificacionPorId(@PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar las notificaciones de un usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Listado de notificaciones del usuario")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<List<Notificacion>> listarNotificacionesPorUsuario(@PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId);
        return ResponseEntity.ok(notificaciones);
    }

    @GetMapping("/usuario/{usuarioId}/no-leidas")
    @Operation(summary = "Listar las notificaciones no leídas de un usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Listado de notificaciones no leídas")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<List<Notificacion>> listarNotificacionesNoLeidas(@PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId);
        return ResponseEntity.ok(notificaciones);
    }

    @PutMapping("/{id}/leida")
    @Operation(summary = "Marcar una notificación como leída por su ID")
    @ApiResponse(responseCode = "204", description = "Notificación marcada como leída")
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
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
