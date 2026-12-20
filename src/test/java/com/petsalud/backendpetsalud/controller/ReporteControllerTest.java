package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ProductoDemandadoDTO;
import com.petsalud.backendpetsalud.dto.ReporteDemandaDTO;
import com.petsalud.backendpetsalud.dto.ServicioDemandadoDTO;
import com.petsalud.backendpetsalud.dto.TendenciaCategoriaDTO;
import com.petsalud.backendpetsalud.service.ReporteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteControllerTest {

    @Mock
    private ReporteService reporteService;

    @InjectMocks
    private ReporteController reporteController;

    @Test
    void obtenerReporteDemanda_conFechas_parseaYDelegaAlServicio() {
        String inicioStr = "2026-01-01T00:00:00";
        String finStr = "2026-01-31T23:59:59";
        LocalDateTime inicio = LocalDateTime.parse(inicioStr);
        LocalDateTime fin = LocalDateTime.parse(finStr);
        ReporteDemandaDTO dto = ReporteDemandaDTO.builder().build();

        when(reporteService.generarReporteDemanda(inicio, fin)).thenReturn(dto);

        ResponseEntity<ReporteDemandaDTO> respuesta = reporteController.obtenerReporteDemanda(inicioStr, finStr);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertSame(dto, respuesta.getBody());
        verify(reporteService).generarReporteDemanda(inicio, fin);
    }

    @Test
    void obtenerReporteDemanda_sinFechas_enviaNullAlServicio() {
        ReporteDemandaDTO dto = ReporteDemandaDTO.builder().build();

        when(reporteService.generarReporteDemanda(null, null)).thenReturn(dto);

        ResponseEntity<ReporteDemandaDTO> respuesta = reporteController.obtenerReporteDemanda(null, null);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertSame(dto, respuesta.getBody());
        verify(reporteService).generarReporteDemanda(null, null);
    }

    @Test
    void obtenerProductosMasDemandados_delegaConLimite() {
        List<ProductoDemandadoDTO> lista = List.of(ProductoDemandadoDTO.builder().build());
        when(reporteService.obtenerProductosMasDemandados(5)).thenReturn(lista);

        ResponseEntity<List<ProductoDemandadoDTO>> respuesta = reporteController.obtenerProductosMasDemandados(5);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(lista, respuesta.getBody());
        verify(reporteService).obtenerProductosMasDemandados(5);
    }

    @Test
    void obtenerServiciosMasDemandados_delegaConLimite() {
        List<ServicioDemandadoDTO> lista = List.of(ServicioDemandadoDTO.builder().build());
        when(reporteService.obtenerServiciosMasDemandados(10)).thenReturn(lista);

        ResponseEntity<List<ServicioDemandadoDTO>> respuesta = reporteController.obtenerServiciosMasDemandados(10);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(lista, respuesta.getBody());
        verify(reporteService).obtenerServiciosMasDemandados(10);
    }

    @Test
    void obtenerTendenciasCompra_conFechas_parseaYDelegaAlServicio() {
        String inicioStr = "2026-02-01T08:00:00";
        String finStr = "2026-02-28T20:00:00";
        LocalDateTime inicio = LocalDateTime.parse(inicioStr);
        LocalDateTime fin = LocalDateTime.parse(finStr);
        List<TendenciaCategoriaDTO> lista = List.of(TendenciaCategoriaDTO.builder().build());

        when(reporteService.obtenerTendenciasPorCategoria(inicio, fin)).thenReturn(lista);

        ResponseEntity<List<TendenciaCategoriaDTO>> respuesta = reporteController.obtenerTendenciasCompra(inicioStr, finStr);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(lista, respuesta.getBody());
        verify(reporteService).obtenerTendenciasPorCategoria(inicio, fin);
    }

    @Test
    void obtenerTendenciasCompra_sinFechas_enviaNullAlServicio() {
        List<TendenciaCategoriaDTO> lista = List.of(TendenciaCategoriaDTO.builder().build());

        when(reporteService.obtenerTendenciasPorCategoria(null, null)).thenReturn(lista);

        ResponseEntity<List<TendenciaCategoriaDTO>> respuesta = reporteController.obtenerTendenciasCompra(null, null);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(lista, respuesta.getBody());
        verify(reporteService).obtenerTendenciasPorCategoria(null, null);
    }
}