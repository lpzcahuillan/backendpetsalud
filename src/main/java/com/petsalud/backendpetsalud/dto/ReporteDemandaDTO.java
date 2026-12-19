package com.petsalud.backendpetsalud.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Reporte consolidado de demanda de productos, servicios veterinarios y tendencias de compra.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteDemandaDTO {
    private LocalDateTime fechaGeneracion;
    private long totalVentas;
    private BigDecimal ingresosTotales;
    private BigDecimal ticketPromedio;
    private List<ProductoDemandadoDTO> productosMasDemandados;
    private List<TendenciaCategoriaDTO> tendenciasPorCategoria;
    private List<ServicioDemandadoDTO> serviciosMasDemandados;
}
