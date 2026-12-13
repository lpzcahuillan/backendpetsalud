package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.hateoas.ExpedienteMedicoModelAssembler;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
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
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes médicos", description = "Gestión de expedientes médicos")
@ApiSecuredResponses
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @Autowired
    private ExpedienteMedicoModelAssembler expedienteMedicoModelAssembler;

    @GetMapping
    @Operation(summary = "Listar todos los expedientes médicos registrados")
    @ApiResponse(responseCode = "200", description = "Listado completo de expedientes médicos")
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarTodosLosRegistros() {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarTodosLosRegistros();
        return ResponseEntity.ok(expedienteMedicoModelAssembler.toCollectionModel(
                registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosRegistros()).withSelfRel()
        ));
    }

    @PostMapping
    @Operation(summary = "Registrar una consulta en el expediente médico con ID de mascota, veterinario y detalle clínico")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(value = "{\"descripcion\":\"Control general\",\"diagnostico\":\"Paciente sano\",\"tratamiento\":\"Vacuna antirrábica anual\"}")
            )
    )
    @ApiResponse(responseCode = "200", description = "Registro completado")
    @ApiResponse(responseCode = "400", description = "Datos incompletos, mascota/veterinario no encontrado o usuario sin rol VETERINARIO", content = @Content)
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregarRegistro(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @RequestBody ExpedienteMedico registro) {
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, registro);
        return ResponseEntity.ok(expedienteMedicoModelAssembler.toModel(nuevoRegistro));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un registro médico por el ID del expediente")
    @ApiResponse(responseCode = "200", description = "Expediente encontrado")
    @ApiResponse(responseCode = "404", description = "Expediente no existe", content = @Content)
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeExpediente(authentication, #id))")
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistroPorId(@PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(expedienteMedicoModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Obtener los expedientes médicos de una mascota por su ID")
    @ApiResponse(responseCode = "200", description = "Listado de expedientes médicos de la mascota")
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #mascotaId))")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistrosPorMascota(
            @PathVariable Long mascotaId) {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId);
        return ResponseEntity.ok(expedienteMedicoModelAssembler.toCollectionModel(
                registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel()
        ));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un expediente médico por su ID")
    @ApiResponse(responseCode = "204", description = "Expediente eliminado")
    @ApiResponse(responseCode = "400", description = "Expediente médico no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarRegistro(@PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }
}
