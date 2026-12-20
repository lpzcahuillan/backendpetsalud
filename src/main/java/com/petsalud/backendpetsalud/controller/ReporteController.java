package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.dto.ProductoDemandadoDTO;
import com.petsalud.backendpetsalud.dto.ReporteDemandaDTO;
import com.petsalud.backendpetsalud.dto.ServicioDemandadoDTO;
import com.petsalud.backendpetsalud.dto.TendenciaCategoriaDTO;
import com.petsalud.backendpetsalud.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Controlador REST de reportes gerenciales sobre demanda de productos,
 * servicios veterinarios y tendencias de compra.
 */
@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes", description = "Gestión de reportes de ventas")
@ApiSecuredResponses
public class ReporteController {

    private final ReporteService reporteService;

    @Autowired
    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/demanda")
    @Operation(summary = "Genera un reporte que incluye: total de ventas, ingresos totales \n" +
            "valor promedio del ticket, top 10 productos, top 10 servicios y tendencias en ventas")
    @ApiResponse(responseCode = "200", description = "Reporte general generado")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<ReporteDemandaDTO> obtenerReporteDemanda(
            @RequestParam(required = false) String inicio,
            @RequestParam(required = false) String fin) {
        LocalDateTime fechaInicio = inicio != null ? LocalDateTime.parse(inicio) : null;
        LocalDateTime fechaFin = fin != null ? LocalDateTime.parse(fin) : null;
        return ResponseEntity.ok(reporteService.generarReporteDemanda(fechaInicio, fechaFin));
    }

    @GetMapping("/productos-mas-demandados")
    @Operation(summary = "Genera un reporte que incluye: top 10 productos")
    @ApiResponse(responseCode = "200", description = "Reporte top de productos generado")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<List<ProductoDemandadoDTO>> obtenerProductosMasDemandados(
            @RequestParam(defaultValue = "10") int limite) {
        return ResponseEntity.ok(reporteService.obtenerProductosMasDemandados(limite));
    }

    @GetMapping("/servicios-mas-demandados")
    @Operation(summary = "Genera un reporte que incluye: top 10 servicios")
    @ApiResponse(responseCode = "200", description = "Reporte top de servicios generado")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<List<ServicioDemandadoDTO>> obtenerServiciosMasDemandados(
            @RequestParam(defaultValue = "10") int limite) {
        return ResponseEntity.ok(reporteService.obtenerServiciosMasDemandados(limite));
    }

    @GetMapping("/tendencias-compra")
    @Operation(summary = "Genera un reporte que incluye: tendencias en ventas")
    @ApiResponse(responseCode = "200", description = "Tendencias en ventas detectadas")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<List<TendenciaCategoriaDTO>> obtenerTendenciasCompra(
            @RequestParam(required = false) String inicio,
            @RequestParam(required = false) String fin) {
        LocalDateTime fechaInicio = inicio != null ? LocalDateTime.parse(inicio) : null;
        LocalDateTime fechaFin = fin != null ? LocalDateTime.parse(fin) : null;
        return ResponseEntity.ok(reporteService.obtenerTendenciasPorCategoria(fechaInicio, fechaFin));
    }
}
