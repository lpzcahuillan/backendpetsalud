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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteServiceImplTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private CitaRepository citaRepository;

    @InjectMocks
    private ReporteServiceImpl reporteService;

    @Test
    void generarReporteDemanda_conRangoFechas_calculaTotalesYTicketPromedio() {
        LocalDateTime inicio = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 1, 31, 23, 59);

        Producto prodAlimento = crearProducto(1L, "Royal Canin", "Alimentos", new BigDecimal("20000"));
        Producto prodJuguete = crearProducto(2L, "Pelota", "  ", new BigDecimal("10000"));

        Venta venta1 = crearVenta(new BigDecimal("30000"), List.of(prodAlimento, prodJuguete));
        Venta venta2 = crearVenta(null, List.of(prodAlimento));

        Cita cita1 = crearCita("Vacunación", CitaServiceImpl.ESTADO_COMPLETADA);
        Cita cita2 = crearCita("vacunación", CitaServiceImpl.ESTADO_CANCELADA);
        Cita cita3 = crearCita("  ", CitaServiceImpl.ESTADO_AGENDADA);

        when(ventaRepository.findByFechaBetween(inicio, fin)).thenReturn(List.of(venta1, venta2));
        when(citaRepository.findByFechaHoraBetween(inicio, fin)).thenReturn(List.of(cita1, cita2, cita3));

        ReporteDemandaDTO reporte = reporteService.generarReporteDemanda(inicio, fin);

        assertEquals(2, reporte.getTotalVentas());
        assertEquals(new BigDecimal("30000"), reporte.getIngresosTotales());
        assertEquals(new BigDecimal("15000.00"), reporte.getTicketPromedio());
        assertNotNull(reporte.getFechaGeneracion());

        assertEquals(2, reporte.getProductosMasDemandados().size());
        assertEquals(1L, reporte.getProductosMasDemandados().get(0).getProductoId());
        assertEquals(2L, reporte.getProductosMasDemandados().get(0).getUnidadesVendidas());

        assertEquals(2, reporte.getTendenciasPorCategoria().size());
        assertEquals("Alimentos", reporte.getTendenciasPorCategoria().get(0).getCategoria());
        assertEquals(new BigDecimal("80.00"), reporte.getTendenciasPorCategoria().get(0).getParticipacionPorcentaje());
        assertEquals("Sin categoria", reporte.getTendenciasPorCategoria().get(1).getCategoria());

        assertEquals(2, reporte.getServiciosMasDemandados().size());
        assertEquals("Vacunación", reporte.getServiciosMasDemandados().get(0).getServicio());
        assertEquals(2L, reporte.getServiciosMasDemandados().get(0).getTotalCitas());
        assertEquals(1L, reporte.getServiciosMasDemandados().get(0).getCitasCompletadas());
        assertEquals(1L, reporte.getServiciosMasDemandados().get(0).getCitasCanceladas());
        assertEquals("Consulta general", reporte.getServiciosMasDemandados().get(1).getServicio());
    }

    @Test
    void generarReporteDemanda_sinRangoYSinVentas_retornaTicketCero() {
        when(ventaRepository.findAll()).thenReturn(Collections.emptyList());
        when(citaRepository.findAll()).thenReturn(Collections.emptyList());

        ReporteDemandaDTO reporte = reporteService.generarReporteDemanda(null, null);

        assertEquals(0, reporte.getTotalVentas());
        assertEquals(BigDecimal.ZERO, reporte.getIngresosTotales());
        assertEquals(BigDecimal.ZERO, reporte.getTicketPromedio());
        assertTrue(reporte.getProductosMasDemandados().isEmpty());
        assertTrue(reporte.getTendenciasPorCategoria().isEmpty());
        assertTrue(reporte.getServiciosMasDemandados().isEmpty());
    }

    @Test
    void validarRangoFechas_incompletoOInvertido_lanzaExcepcion() {
        LocalDateTime inicio = LocalDateTime.of(2026, 2, 10, 10, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 2, 1, 10, 0);

        assertThrows(IllegalArgumentException.class,
                () -> reporteService.generarReporteDemanda(inicio, null));
        assertThrows(IllegalArgumentException.class,
                () -> reporteService.generarReporteDemanda(null, fin));
        assertThrows(IllegalArgumentException.class,
                () -> reporteService.generarReporteDemanda(inicio, fin));
    }

    @Test
    void obtenerProductosMasDemandados_ignoraNulosYAplicaLimiteMinimoUno() {
        Producto sinId = crearProducto(null, "Sin ID", "Otros", new BigDecimal("5000"));
        Producto sinPrecio = crearProducto(10L, "Correa", "Accesorios", null);
        Producto valido = crearProducto(20L, "Collar", "Accesorios", new BigDecimal("8000"));

        Venta ventaConNull = crearVenta(BigDecimal.ZERO, null);
        Venta ventaMixta = crearVenta(new BigDecimal("8000"), Arrays.asList(null, sinId, sinPrecio, valido));

        when(ventaRepository.findAll()).thenReturn(List.of(ventaConNull, ventaMixta));

        List<ProductoDemandadoDTO> resultado = reporteService.obtenerProductosMasDemandados(0);

        assertEquals(1, resultado.size());
        assertEquals(20L, resultado.get(0).getProductoId());
        assertEquals(new BigDecimal("8000"), resultado.get(0).getIngresosGenerados());
    }

    @Test
    void obtenerServiciosMasDemandados_conLimiteNegativo_retornaTopUno() {
        Cita c1 = crearCita("Control", CitaServiceImpl.ESTADO_COMPLETADA);
        Cita c2 = crearCita("Control", CitaServiceImpl.ESTADO_AGENDADA);
        Cita c3 = crearCita(null, CitaServiceImpl.ESTADO_CANCELADA);

        when(citaRepository.findAll()).thenReturn(List.of(c1, c2, c3));

        List<ServicioDemandadoDTO> resultado = reporteService.obtenerServiciosMasDemandados(-5);

        assertEquals(1, resultado.size());
        assertEquals("Control", resultado.get(0).getServicio());
        assertEquals(2L, resultado.get(0).getTotalCitas());
    }

    @Test
    void obtenerTendenciasPorCategoria_conIngresosCeroEIgnorandoNulos_retornaPorcentajeCero() {
        Producto sinPrecio = crearProducto(1L, "Muestra", null, null);
        Venta ventaSinProductos = crearVenta(BigDecimal.ZERO, null);
        Venta ventaMuestra = crearVenta(BigDecimal.ZERO, Arrays.asList(null, sinPrecio));

        when(ventaRepository.findAll()).thenReturn(List.of(ventaSinProductos, ventaMuestra));

        List<TendenciaCategoriaDTO> tendencias = reporteService.obtenerTendenciasPorCategoria(null, null);

        assertEquals(1, tendencias.size());
        assertEquals("Sin categoria", tendencias.get(0).getCategoria());
        assertEquals(BigDecimal.ZERO, tendencias.get(0).getIngresosGenerados());
        assertEquals(BigDecimal.ZERO, tendencias.get(0).getParticipacionPorcentaje());
    }

    private Producto crearProducto(Long id, String nombre, String categoria, BigDecimal precio) {
        Producto producto = new Producto();
        producto.setId(id);
        producto.setNombre(nombre);
        producto.setCategoria(categoria);
        producto.setPrecio(precio);
        return producto;
    }

    private Venta crearVenta(BigDecimal total, List<Producto> productos) {
        Venta venta = new Venta();
        venta.setTotal(total);
        venta.setProductos(productos);
        return venta;
    }

    private Cita crearCita(String motivo, String estado) {
        Cita cita = new Cita();
        cita.setMotivo(motivo);
        cita.setEstado(estado);
        return cita;
    }
}