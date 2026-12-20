package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.ProductoDemandadoDTO;
import com.petsalud.backendpetsalud.dto.ReporteDemandaDTO;
import com.petsalud.backendpetsalud.dto.ServicioDemandadoDTO;
import com.petsalud.backendpetsalud.dto.TendenciaCategoriaDTO;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio analitico que construye reportes de productos y servicios mas demandados,
 * asi como tendencias de compra por categoria para la gerencia de Clinica PetSalud.
 */
@Service
public class ReporteServiceImpl implements ReporteService {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final VentaRepository ventaRepository;
    private final CitaRepository citaRepository;

    @Autowired
    public ReporteServiceImpl(VentaRepository ventaRepository, CitaRepository citaRepository) {
        this.ventaRepository = ventaRepository;
        this.citaRepository = citaRepository;
    }

    @Override
    public ReporteDemandaDTO generarReporteDemanda(LocalDateTime inicio, LocalDateTime fin) {
        validarRangoFechas(inicio, fin);

        List<Venta> ventas = consultarVentas(inicio, fin);
        List<Cita> citas = consultarCitas(inicio, fin);

        BigDecimal ingresosTotales = ventas.stream()
                .map(Venta::getTotal)
                .filter(total -> total != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal ticketPromedio = ventas.isEmpty()
                ? BigDecimal.ZERO
                : ingresosTotales.divide(BigDecimal.valueOf(ventas.size()), 2, RoundingMode.HALF_UP);

        return ReporteDemandaDTO.builder()
                .fechaGeneracion(LocalDateTime.now())
                .totalVentas(ventas.size())
                .ingresosTotales(ingresosTotales)
                .ticketPromedio(ticketPromedio)
                .productosMasDemandados(calcularProductosMasDemandados(ventas, 10))
                .tendenciasPorCategoria(calcularTendenciasPorCategoria(ventas))
                .serviciosMasDemandados(calcularServiciosMasDemandados(citas, 10))
                .build();
    }

    @Override
    public List<ProductoDemandadoDTO> obtenerProductosMasDemandados(int limite) {
        int limiteSeguro = Math.max(limite, 1);
        return calcularProductosMasDemandados(ventaRepository.findAll(), limiteSeguro);
    }

    @Override
    public List<ServicioDemandadoDTO> obtenerServiciosMasDemandados(int limite) {
        int limiteSeguro = Math.max(limite, 1);
        return calcularServiciosMasDemandados(citaRepository.findAll(), limiteSeguro);
    }

    @Override
    public List<TendenciaCategoriaDTO> obtenerTendenciasPorCategoria(LocalDateTime inicio, LocalDateTime fin) {
        validarRangoFechas(inicio, fin);
        return calcularTendenciasPorCategoria(consultarVentas(inicio, fin));
    }

    private void validarRangoFechas(LocalDateTime inicio, LocalDateTime fin) {
        if ((inicio != null && fin == null) || (inicio == null && fin != null)) {
            throw new IllegalArgumentException("Debe indicar tanto fecha de inicio como fecha de fin");
        }
        if (inicio != null && fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
    }

    private List<Venta> consultarVentas(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio != null && fin != null) {
            return ventaRepository.findByFechaBetween(inicio, fin);
        }
        return ventaRepository.findAll();
    }

    private List<Cita> consultarCitas(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio != null && fin != null) {
            return citaRepository.findByFechaHoraBetween(inicio, fin);
        }
        return citaRepository.findAll();
    }

    private List<ProductoDemandadoDTO> calcularProductosMasDemandados(List<Venta> ventas, int limite) {
        Map<Long, ProductoDemandadoDTO> acumulado = new LinkedHashMap<>();

        for (Venta venta : ventas) {
            if (venta.getProductos() == null) {
                continue;
            }
            for (Producto producto : venta.getProductos()) {
                if (producto == null || producto.getId() == null) {
                    continue;
                }
                BigDecimal precio = producto.getPrecio() != null ? producto.getPrecio() : BigDecimal.ZERO;
                ProductoDemandadoDTO dto = acumulado.computeIfAbsent(producto.getId(), id ->
                        ProductoDemandadoDTO.builder()
                                .productoId(id)
                                .nombre(producto.getNombre())
                                .categoria(normalizarCategoria(producto.getCategoria()))
                                .unidadesVendidas(0L)
                                .ingresosGenerados(BigDecimal.ZERO)
                                .build()
                );
                dto.setUnidadesVendidas(dto.getUnidadesVendidas() + 1);
                dto.setIngresosGenerados(dto.getIngresosGenerados().add(precio));
            }
        }

        return acumulado.values().stream()
                .sorted(Comparator.comparingLong(ProductoDemandadoDTO::getUnidadesVendidas).reversed()
                        .thenComparing(ProductoDemandadoDTO::getIngresosGenerados, Comparator.reverseOrder()))
                .limit(limite)
                .toList();
    }

    private List<TendenciaCategoriaDTO> calcularTendenciasPorCategoria(List<Venta> ventas) {
        Map<String, TendenciaCategoriaDTO> porCategoria = new LinkedHashMap<>();
        BigDecimal totalIngresos = BigDecimal.ZERO;

        for (Venta venta : ventas) {
            if (venta.getProductos() == null) {
                continue;
            }
            for (Producto producto : venta.getProductos()) {
                if (producto == null) {
                    continue;
                }
                String categoria = normalizarCategoria(producto.getCategoria());
                BigDecimal precio = producto.getPrecio() != null ? producto.getPrecio() : BigDecimal.ZERO;
                totalIngresos = totalIngresos.add(precio);

                TendenciaCategoriaDTO dto = porCategoria.computeIfAbsent(categoria, cat ->
                        TendenciaCategoriaDTO.builder()
                                .categoria(cat)
                                .unidadesVendidas(0L)
                                .ingresosGenerados(BigDecimal.ZERO)
                                .participacionPorcentaje(BigDecimal.ZERO)
                                .build()
                );
                dto.setUnidadesVendidas(dto.getUnidadesVendidas() + 1);
                dto.setIngresosGenerados(dto.getIngresosGenerados().add(precio));
            }
        }

        BigDecimal divisor = totalIngresos;
        for (TendenciaCategoriaDTO dto : porCategoria.values()) {
            if (divisor.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal porcentaje = dto.getIngresosGenerados()
                        .multiply(CIEN)
                        .divide(divisor, 2, RoundingMode.HALF_UP);
                dto.setParticipacionPorcentaje(porcentaje);
            }
        }

        return porCategoria.values().stream()
                .sorted(Comparator.comparing(TendenciaCategoriaDTO::getIngresosGenerados, Comparator.reverseOrder())
                        .thenComparing(Comparator.comparingLong(TendenciaCategoriaDTO::getUnidadesVendidas).reversed()))
                .toList();
    }

    private List<ServicioDemandadoDTO> calcularServiciosMasDemandados(List<Cita> citas, int limite) {
        Map<String, ServicioDemandadoDTO> porServicio = new LinkedHashMap<>();

        for (Cita cita : citas) {
            String motivo = (cita.getMotivo() != null && !cita.getMotivo().isBlank())
                    ? cita.getMotivo().trim()
                    : "Consulta general";
            String clave = motivo.toLowerCase();

            ServicioDemandadoDTO dto = porServicio.computeIfAbsent(clave, k ->
                    ServicioDemandadoDTO.builder()
                            .servicio(motivo)
                            .totalCitas(0L)
                            .citasCompletadas(0L)
                            .citasCanceladas(0L)
                            .build()
            );

            dto.setTotalCitas(dto.getTotalCitas() + 1);
            if (CitaServiceImpl.ESTADO_COMPLETADA.equals(cita.getEstado())) {
                dto.setCitasCompletadas(dto.getCitasCompletadas() + 1);
            } else if (CitaServiceImpl.ESTADO_CANCELADA.equals(cita.getEstado())) {
                dto.setCitasCanceladas(dto.getCitasCanceladas() + 1);
            }
        }

        return porServicio.values().stream()
                .sorted(Comparator.comparingLong(ServicioDemandadoDTO::getTotalCitas).reversed())
                .limit(limite)
                .toList();
    }

    private String normalizarCategoria(String categoria) {
        return (categoria != null && !categoria.isBlank()) ? categoria.trim() : "Sin categoria";
    }
}
