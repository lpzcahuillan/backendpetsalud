package com.petsalud.backendpetsalud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.security.GlobalExceptionHandler;
import com.petsalud.backendpetsalud.security.JwtAuthenticationFilter;
import com.petsalud.backendpetsalud.security.SecurityAuditService;
import com.petsalud.backendpetsalud.service.VentaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false) // Los test de seguridad están en su propia clase
@WebMvcTest(VentaController.class)
@DisplayName("Pruebas de lógica de Ventas Controller")
public class VentaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private VentaService ventaService;

    @MockBean
    private SecurityAuditService securityAuditService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    // Variables para el beforeEach
    private Venta venta;
    private Usuario cliente;
    private Producto producto1, producto2, producto3;
    private List<Producto> listaProductos;
    private List<Venta> listaVentas;
    private List<Long> idsProductos;

    @BeforeEach
    void setUpDatos() {

        cliente = Usuario.builder().id(1L).nombre("Dante").telefono("924549803")
                .rol(Rol.valueOf("CLIENTE")).build();

        producto1 = Producto.builder().id(1L).nombre("Hueso")
                .precio(BigDecimal.valueOf(5000.00)).stock(100).build();
        producto2 = Producto.builder().id(2L).nombre("Bola Estambre")
                .precio(BigDecimal.valueOf(10000.00)).stock(50).build();
        producto3 = Producto.builder().id(3L).nombre("Cama")
                .precio(BigDecimal.valueOf(15000.00)).stock(10).build();

        listaProductos = new ArrayList<>();
        listaProductos.add(producto1);
        listaProductos.add(producto2);
        listaProductos.add(producto3);

        idsProductos = new ArrayList<>();
        idsProductos.add(listaProductos.get(0).getId());
        idsProductos.add(listaProductos.get(1).getId());
        idsProductos.add(listaProductos.get(2).getId());

        venta = new Venta();
        venta = Venta.builder().id(1L).fecha(LocalDate.of(2026, 11, 10).atStartOfDay())
                .total(BigDecimal.valueOf(15000.00)).usuario(cliente).productos(listaProductos).build();

        listaVentas = new ArrayList<>();
        listaVentas.add(venta);
    }

    @Test
    @DisplayName("POST - Realizando venta")
    void realizarVentaTest_DebeDevolderOk200() throws Exception {

        when(ventaService.realizarVenta(1L, idsProductos))
                .thenReturn(venta);


        mockMvc.perform(post("/api/ventas")
                .param("usuarioId", "1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(idsProductos)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.usuario.id").value(1))
                .andExpect(jsonPath("$.productos.length()").value(3));

    }

    @Test
    @DisplayName("GET - Obtiene las ventas por ID - HAPPY CASE")
    void obtenerVentaPorId_RespondeIsOk200() throws Exception {
        when(ventaService.obtenerVentaPorId(1L)).thenReturn(Optional.ofNullable(venta));

        mockMvc.perform(get("/api/ventas/{id}", 1L)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.productos.length()").value(3))
                .andExpect(jsonPath("$.productos[0].precio").value(BigDecimal.valueOf(5000.00)));
    }

    @Test
    @DisplayName("GET - Venta no existente")
    void obtenerVentaPorId_NoExiste_DevuelveNotFound() throws Exception {
        when(ventaService.obtenerVentaPorId(2L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/ventas/{id}", 2L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET - Obtiene las ventas que realizo un usuario por su ID")
    void listarVentasPorUsuarioTest() throws Exception {
        when(ventaService.listarVentasPorUsuario(1L))
                .thenReturn(listaVentas);

        mockMvc.perform(get("/api/ventas/usuario/{usuarioId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].productos.length()").value(3))
                .andExpect(jsonPath("$[0].usuario.nombre").value("Dante"));

    }

    @Test
    @DisplayName("GET - Usuario no encontrado")
    void listarVentasPorUsuarios_NoExisteUsuario_DevuelveNotFound() throws Exception {
        when(ventaService.listarVentasPorUsuario(2L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));

        mockMvc.perform(get("/api/ventas/usuario/{usuarioID}", 2L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET - Usuario devuelve una lista de ventas vacía")
    void listarVentasPorUsuario_DevuelveListaVacia_IsOk200() throws Exception {

        when(ventaService.listarVentasPorUsuario(99L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/ventas/usuario/{usuarioID}", 99l))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

    }

    @Test
    @DisplayName("GET - Se listan todas las ventas")
    void listarTodasLasVentasTest() throws Exception {
        Usuario cliente2 = new Usuario();
        cliente2 = Usuario.builder().id(2L).nombre("Paco").build();

        List<Producto> listaProducto2 = new ArrayList<>();
        listaProducto2.add(producto1);
        listaProducto2.add(producto3);

        Venta venta2 = new Venta();
        venta2 = Venta.builder().id(2L).fecha(LocalDate.of(2026, 12, 1).atStartOfDay())
                .total(BigDecimal.valueOf(35000.00)).usuario(cliente2).productos(listaProducto2).build();

        listaVentas.add(venta2);

        when(ventaService.listarTodasLasVentas())
                .thenReturn(listaVentas);

        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[0].productos.length()").value(3))
                .andExpect(jsonPath("$[1].productos.length()").value(2))
                .andExpect(jsonPath("$[1].usuario.nombre").value("Paco"));
    }

}
