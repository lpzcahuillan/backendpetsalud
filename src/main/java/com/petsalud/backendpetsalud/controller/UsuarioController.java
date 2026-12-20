package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.hateoas.UsuarioModelAssembler;
import com.petsalud.backendpetsalud.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Gestión de usuarios registrados")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioModelAssembler usuarioModelAssembler;

    @Autowired
    public UsuarioController(
            UsuarioService usuarioService,
            UsuarioModelAssembler usuarioModelAssembler) {
        this.usuarioService = usuarioService;
        this.usuarioModelAssembler = usuarioModelAssembler;
    }

    @PostMapping("/registro")
    @SecurityRequirements
    @Operation(summary = "Registro público de usuario")
    @ApiResponse(responseCode = "200", description = "Registro de usuario exitoso")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o email ya registrado", content = @Content)
    public ResponseEntity<EntityModel<Usuario>> registrarUsuario(@RequestBody Usuario usuario) {
        // Forzar Rol.CLIENTE en autorregistro publico para prevenir escalacion de privilegios (Mass Assignment)
        usuario.setRol(Rol.CLIENTE);
        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);
        return ResponseEntity.ok(usuarioModelAssembler.toModel(nuevoUsuario));
    }

    @PostMapping("/staff")
    @Operation(summary = "Incluye un nuevo colaborador como usuario")
    @ApiResponse(responseCode = "200", description = "Miembro del staff creado")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Usuario>> registrarPersonal(@RequestBody Usuario usuario) {
        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioModelAssembler.toModel(nuevoUsuario));
    }

    @GetMapping("/{id}")
    @ApiSecuredResponses
    @Operation(summary = "Obtener un usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Usuario encontrado")
    @ApiResponse(responseCode = "404", description = "Usuario no existe", content = @Content)
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or @seguridadUsuario.esPropioUsuario(authentication, #id)")
    public ResponseEntity<EntityModel<Usuario>> obtenerUsuarioPorId(@PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id)
                .map(usuarioModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @ApiSecuredResponses
    @Operation(summary = "Actualizar un usuario por su ID")
    @ApiResponse(responseCode = "200", description = "Usuario actualizado")
    @ApiResponse(responseCode = "400", description = "Usuario no encontrado", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN') or @seguridadUsuario.esPropioUsuario(authentication, #id)")
    public ResponseEntity<EntityModel<Usuario>> actualizarUsuario(@PathVariable Long id, @RequestBody Usuario usuario) {
        Usuario usuarioActualizado = usuarioService.actualizarUsuario(id, usuario);
        return ResponseEntity.ok(usuarioModelAssembler.toModel(usuarioActualizado));
    }

    @DeleteMapping("/{id}")
    @ApiSecuredResponses
    @Operation(summary = "Eliminar un usuario por su ID")
    @ApiResponse(responseCode = "204", description = "Usuario eliminado")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarUsuario(@PathVariable Long id) {
        usuarioService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @ApiSecuredResponses
    @Operation(summary = "Obtener el listado de todos los usuarios registrados")
    @ApiResponse(responseCode = "200", description = "Listado de usuarios registrados")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Usuario>>> listarUsuarios() {
        List<Usuario> usuarios = usuarioService.listarUsuarios();
        return ResponseEntity.ok(usuarioModelAssembler.toCollectionModel(
                usuarios,
                linkTo(methodOn(UsuarioController.class).listarUsuarios()).withSelfRel()
        ));
    }
}
