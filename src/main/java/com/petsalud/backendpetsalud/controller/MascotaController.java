package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.hateoas.MascotaModelAssembler;
import com.petsalud.backendpetsalud.service.MascotaService;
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
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Gestión de mascotas registradas")
@ApiSecuredResponses
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private MascotaModelAssembler mascotaModelAssembler;

    @GetMapping
    @Operation(summary = "Listar todas las mascotas registradas")
    @ApiResponse(responseCode = "200", description = "Listado completo de mascotas")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarTodasLasMascotas() {
        List<Mascota> mascotas = mascotaService.listarTodasLasMascotas();
        return ResponseEntity.ok(mascotaModelAssembler.toCollectionModel(
                mascotas,
                linkTo(methodOn(MascotaController.class).listarTodasLasMascotas()).withSelfRel()
        ));
    }

    @PostMapping("/propietario/{propietarioId}")
    @Operation(summary = "Registrar mascota asociada a un propietario por ID")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(value = "{\"nombre\":\"Copito\",\"especie\":\"Canino\",\"raza\":\"Poodle\",\"fechaNacimiento\":\"2022-05-14\",\"sexo\":\"Macho\"}")
            )
    )
    @ApiResponse(responseCode = "200", description = "Mascota registrada")
    @ApiResponse(responseCode = "400", description = "Datos de mascota inválidos o propietario no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #propietarioId))")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @PathVariable Long propietarioId,
            @RequestBody Mascota mascota) {
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        return ResponseEntity.ok(mascotaModelAssembler.toModel(nuevaMascota));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener mascota por ID")
    @ApiResponse(responseCode = "200", description = "Mascota encontrada")
    @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #id))")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(@PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(mascotaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar información de la mascota por ID")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    examples = @ExampleObject(value = "{\"nombre\":\"Copito\",\"especie\":\"Canino\",\"raza\":\"Poodle Toy\",\"fechaNacimiento\":\"2022-05-14\",\"sexo\":\"Macho\"}")
            )
    )
    @ApiResponse(responseCode = "200", description = "Datos de mascota actualizados")
    @ApiResponse(responseCode = "400", description = "Datos de mascota inválidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #id))")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
            @PathVariable Long id,
            @RequestBody Mascota mascota) {
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
        return ResponseEntity.ok(mascotaModelAssembler.toModel(mascotaActualizada));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar mascota por ID")
    @ApiResponse(responseCode = "204", description = "Mascota borrada")
    @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarMascota(@PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/propietario/{propietarioId}")
    @Operation(summary = "Obtener listado de mascotas a partir del ID de propietario")
    @ApiResponse(responseCode = "200", description = "Lista de mascotas encontrada")
    @ApiResponse(responseCode = "404", description = "Propietario no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #propietarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
            @PathVariable Long propietarioId) {
        List<Mascota> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId);
        return ResponseEntity.ok(mascotaModelAssembler.toCollectionModel(
                mascotas,
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withSelfRel()
        ));
    }
}
