package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.hateoas.CitaModelAssembler;
import com.petsalud.backendpetsalud.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Gestión de citas registradas")
@ApiSecuredResponses
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private CitaModelAssembler citaModelAssembler;

    @GetMapping
    @Operation(summary = "Listar todas las citas registradas")
    @ApiResponse(responseCode = "200", description = "Listado completo de citas")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarTodasLasCitas() {
        List<Cita> citas = citaService.listarTodasLasCitas();
        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(
                citas,
                linkTo(methodOn(CitaController.class).listarTodasLasCitas()).withSelfRel()
        ));
    }

    @PostMapping
    @Operation(summary = "Registrar una nueva cita con ID de mascota, veterinario, fecha/hora ISO-8601 y motivo")
    @ApiResponse(responseCode = "200", description = "Cita registrada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, formato de fecha incorrecto, mascota/veterinario no encontrado o conflicto de horario", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #mascotaId))")
    public ResponseEntity<EntityModel<Cita>> agendarCita(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora en formato ISO-8601", example = "2026-12-20T10:30:00")
            @RequestParam String fechaHora,
            @RequestParam String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        return ResponseEntity.ok(citaModelAssembler.toModel(nuevaCita));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene una cita por su ID")
    @ApiResponse(responseCode = "200", description = "Cita encontrada")
    @ApiResponse(responseCode = "404", description = "Cita no existe", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeCita(authentication, #id))")
    public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(@PathVariable Long id) {
        return citaService.obtenerCitaPorId(id)
                .map(citaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/estado")
    @Operation(summary = "Actualizar el estado de la cita (Agendada, Completada o Cancelada)")
    @ApiResponse(responseCode = "200", description = "Cita actualizada")
    @ApiResponse(responseCode = "400", description = "Estado inválido, cita no encontrada o transición no permitida", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Cita>> actualizarEstadoCita(@PathVariable Long id, @RequestParam String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(citaModelAssembler.toModel(citaActualizada));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancelar una cita por su ID")
    @ApiResponse(responseCode = "204", description = "Cita cancelada")
    @ApiResponse(responseCode = "400", description = "Cita no encontrada o ya completada", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeCita(authentication, #id))")
    public ResponseEntity<Void> cancelarCita(@PathVariable Long id) {
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Listar las citas por ID de mascota")
    @ApiResponse(responseCode = "200", description = "Listado de citas de la mascota")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #mascotaId))")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorMascota(@PathVariable Long mascotaId) {
        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(
                citas,
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel()
        ));
    }

    @GetMapping("/veterinario/{veterinarioId}")
    @Operation(summary = "Listar las citas por ID de veterinario")
    @ApiResponse(responseCode = "200", description = "Listado de citas del veterinario")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorVeterinario(@PathVariable Long veterinarioId) {
        List<Cita> citas = citaService.listarCitasPorVeterinario(veterinarioId);
        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(
                citas,
                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel()
        ));
    }

    @GetMapping("/entre-fechas")
    @Operation(summary = "Listar las citas por rango de fechas ISO-8601")
    @ApiResponse(responseCode = "200", description = "Listado de citas encontrado para el rango de fechas especificado")
    @ApiResponse(responseCode = "400", description = "Formato o rango de fechas inválido", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasEntreFechas(
            @Parameter(description = "Fecha/hora inicio ISO-8601", example = "2026-12-01T00:00:00")
            @RequestParam String inicio,
            @Parameter(description = "Fecha/hora fin ISO-8601", example = "2026-12-31T23:59:59")
            @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<Cita> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed);
        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(
                citas,
                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel()
        ));
    }

    @GetMapping("/disponibilidad")
    @Operation(summary = "Devuelve una lista de las citas disponibles por rango de fechas ISO-8601")
    @ApiResponse(responseCode = "200", description = "Listado de citas encontrado para el rango de fechas especificado")
    @ApiResponse(responseCode = "400", description = "Formato o rango de fechas inválido", content = @Content)
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> consultarDisponibilidad(
            @RequestParam Long veterinarioId,
            @RequestParam String fechaHora) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        boolean disponible = citaService.verificarDisponibilidadVeterinario(veterinarioId, fechaHoraParsed);
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("veterinarioId", veterinarioId);
        respuesta.put("fechaHora", fechaHoraParsed.toString());
        respuesta.put("disponible", disponible);
        return ResponseEntity.ok(respuesta);
    }
}
