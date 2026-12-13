package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.hateoas.ExpedienteMedicoModelAssembler;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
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
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarTodosLosRegistros() {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarTodosLosRegistros();
        return ResponseEntity.ok(expedienteMedicoModelAssembler.toCollectionModel(
                registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosRegistros()).withSelfRel()
        ));
    }

    @PostMapping
    @Operation(summary = "Registra la consulta en el expediente médico con el ID de la mascota, veterinario y el texto de registro")
    @ApiResponse(responseCode = "200", description = "Registro completado")
    @ApiResponse(responseCode = "404", description = "Mascota o veterinario no existe", content = @Content)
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
    @Operation(summary = "Obtiene los expedientes de una mascota por el ID de la mascota")
    @ApiResponse(responseCode = "200", description = "Lista de expedientes médicos encontrado")
    @ApiResponse(responseCode = "404", description = "Mascota no existe", content = @Content)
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
    @Operation(summary = "Eliminar un expediente por su ID")
    @ApiResponse(responseCode = "204", description = "Expediente eliminado")
    @ApiResponse(responseCode = "404", description = "Expediente no existe", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarRegistro(@PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }
}
