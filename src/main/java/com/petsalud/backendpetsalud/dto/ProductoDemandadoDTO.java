package com.petsalud.backendpetsalud.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Resumen de demanda acumulada para un producto en el catalogo de Clinica PetSalud.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductoDemandadoDTO {
    private Long productoId;
    private String nombre;
    private String categoria;
    private long unidadesVendidas;
    private BigDecimal ingresosGenerados;
}
