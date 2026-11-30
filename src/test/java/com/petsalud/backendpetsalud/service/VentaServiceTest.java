package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - VentaServiceImpl (Lógica de Negocio)")
public class VentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Producto producto1;
    private Producto producto2;
    private Usuario cliente;
    private Venta venta;

    @BeforeEach
    void setUp() {
        cliente = Usuario.builder().id(1L).nombre("Dante").build();

        producto1 = Producto.builder().id(1L).nombre("Hueso").precio(BigDecimal.valueOf(5000.00))
                .stock(10).build();

        producto2 = Producto.builder().id(2L).nombre("Cama").precio(BigDecimal.valueOf(15000.00))
                .stock(5).build();

        venta = Venta.builder().id(1L).usuario(cliente)
                .total(BigDecimal.valueOf(20000.00)).build();
    }

    @Test
    @DisplayName("realizarVenta: Happy Path - Calcula total y guarda venta")
    void realizarVenta_HappyPath() {
        // ARRANGE
        List<Long> idsProductos = List.of(1L, 2L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto1, producto2));
        when(ventaRepository.save(any(Venta.class))).thenReturn(venta);

        // ACT
        Venta resultado = ventaService.realizarVenta(1L, idsProductos);

        // ASSERT
        assertThat(resultado).isNotNull();
        assertThat(resultado.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(20000.00)); // 5000 + 15000
        assertThat(resultado.getUsuario().getId()).isEqualTo(1L);

        // Verificamos que el stock se haya descontado
        assertThat(producto1.getStock()).isEqualTo(9);  // Era 10, ahora 9
        assertThat(producto2.getStock()).isEqualTo(4);  // Era 5, ahora 4

        // Verificamos que se guardaron los cambios en el repositorio
        verify(ventaRepository).save(any(Venta.class));
        verify(productoRepository, times(2)).save(any(Producto.class)); // Se guardan los 2 productos con stock actualizado
    }

    @Test
    @DisplayName("realizarVenta: Lista de productos vacía lanza IllegalArgumentException")
    void realizarVenta_ListaVacia_LanzaExcepcion() {
        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("al menos un producto");

        verifyNoInteractions(ventaRepository, usuarioRepository, productoRepository);
    }

    @Test
    @DisplayName("realizarVenta: Usuario no existe lanza IllegalArgumentException")
    void realizarVenta_UsuarioNoExiste_LanzaExcepcion() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(1L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Usuario no encontrado");

        verifyNoInteractions(ventaRepository, productoRepository);
    }

    @Test
    @DisplayName("realizarVenta: Productos no encontrados lanza IllegalArgumentException")
    void realizarVenta_ProductosNoEncontrados_LanzaExcepcion() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        // Simulamos que el repositorio encuentra solo 1 producto, pero pedimos 2
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto1));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(1L, 2L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Algunos productos no fueron encontrados");

        verifyNoInteractions(ventaRepository);
    }

    @Test
    @DisplayName("realizarVenta: Stock insuficiente lanza IllegalArgumentException")
    void realizarVenta_StockInsuficiente_LanzaExcepcion() {
        producto1.setStock(0); // Modificamos el stock para simular escasez

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto1));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(1L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no tiene stock suficiente");

        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("realizarVenta: Precio negativo lanza IllegalArgumentException")
    void realizarVenta_PrecioInvalido_LanzaExcepcion() {
        producto1.setPrecio(BigDecimal.valueOf(-100)); // Precio negativo

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto1));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, List.of(1L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("precio invalido");

        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("realizarVenta: Si falla el segundo producto por stock, no descuenta stock del primero (fail-fast)")
    void realizarVenta_SegundoProductoSinStock_NoDescuentaPrimero() {
        producto2.setStock(0);
        List<Long> idsProductos = List.of(1L, 2L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto1, producto2));

        assertThatThrownBy(() -> ventaService.realizarVenta(1L, idsProductos))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no tiene stock suficiente");

        assertThat(producto1.getStock()).isEqualTo(10);
        verify(productoRepository, never()).save(any());
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("realizarVenta: IDs repetidos descuentan la cantidad acumulada y calculan el total exacto")
    void realizarVenta_ProductosRepetidos_DescuentaCantidadCorrecta() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto1));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(inv -> inv.getArgument(0));

        Venta resultado = ventaService.realizarVenta(1L, List.of(1L, 1L));

        assertThat(resultado.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(10000.00));
        assertThat(producto1.getStock()).isEqualTo(8);
        verify(productoRepository, times(1)).save(producto1);
        verify(ventaRepository).save(any(Venta.class));
    }


}
