package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.ProductoDemandadoDTO;
import com.petsalud.backendpetsalud.dto.ReporteDemandaDTO;
import com.petsalud.backendpetsalud.dto.ServicioDemandadoDTO;
import com.petsalud.backendpetsalud.dto.TendenciaCategoriaDTO;

import java.time.LocalDateTime;
import java.util.List;

public interface ReporteService {
    ReporteDemandaDTO generarReporteDemanda(LocalDateTime inicio, LocalDateTime fin);
    List<ProductoDemandadoDTO> obtenerProductosMasDemandados(int limite);
    List<ServicioDemandadoDTO> obtenerServiciosMasDemandados(int limite);
    List<TendenciaCategoriaDTO> obtenerTendenciasPorCategoria(LocalDateTime inicio, LocalDateTime fin);
}
