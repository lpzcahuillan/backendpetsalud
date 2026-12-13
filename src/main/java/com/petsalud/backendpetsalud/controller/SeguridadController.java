package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.dto.EventoSeguridadDTO;
import com.petsalud.backendpetsalud.security.SecurityAuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador de monitoreo de seguridad y auditoria de actividades sospechosas.
 * Restringido exclusivamente a roles GERENTE y ADMIN.
 */
@RestController
@RequestMapping("/api/seguridad")
@Tag(name = "Seguridad y Auditoría", description = "Monitoreo de eventos de seguridad y auditoría")
@ApiSecuredResponses
public class SeguridadController {

    @Autowired
    private SecurityAuditService securityAuditService;

    @GetMapping("/eventos")
    @Operation(summary = "Obtener los eventos recientes de auditoría de seguridad")
    @ApiResponse(responseCode = "200", description = "Listado de eventos de seguridad recientes")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<List<EventoSeguridadDTO>> obtenerEventosSeguridad() {
        return ResponseEntity.ok(securityAuditService.obtenerEventosRecientes());
    }
}
