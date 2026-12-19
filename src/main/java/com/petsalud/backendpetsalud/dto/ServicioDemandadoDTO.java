package com.petsalud.backendpetsalud.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resumen de demanda por tipo o motivo de servicio veterinario agendado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServicioDemandadoDTO {
    private String servicio;
    private long totalCitas;
    private long citasCompletadas;
    private long citasCanceladas;
}
