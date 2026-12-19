package com.petsalud.backendpetsalud.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Tendencia de compra agrupada por categoria de productos.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TendenciaCategoriaDTO {
    private String categoria;
    private long unidadesVendidas;
    private BigDecimal ingresosGenerados;
    private BigDecimal participacionPorcentaje;
}
