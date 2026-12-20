package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - RecompensaServiceImpl")
class RecompensaServiceImplTest {

    @Mock
    private RecompensaRepository recompensaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private RecompensaServiceImpl recompensaService;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        cliente = Usuario.builder()
                .id(1L)
                .email("cliente@petsalud.cl")
                .nombre("Camila")
                .apellido("Munoz")
                .rol(Rol.CLIENTE)
                .build();
    }

    @Test
    @DisplayName("agregarRecompensa registra puntos, normaliza descripcion y asigna fecha")
    void agregarRecompensa_Exitoso() {
        Recompensa entrada = Recompensa.builder()
                .puntos(120)
                .descripcion("  Bono por campaña fidelidad  ")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> {
            Recompensa guardada = inv.getArgument(0);
            guardada.setId(10L);
            return guardada;
        });

        Recompensa resultado = recompensaService.agregarRecompensa(1L, entrada);

        assertThat(resultado.getId()).isEqualTo(10L);
        assertThat(resultado.getUsuario()).isEqualTo(cliente);
        assertThat(resultado.getPuntos()).isEqualTo(120);
        assertThat(resultado.getDescripcion()).isEqualTo("Bono por campaña fidelidad");
        assertThat(resultado.getFecha()).isNotNull();
        verify(recompensaRepository).save(entrada);
    }

    @Test
    @DisplayName("agregarRecompensa rechaza recompensa nula, puntos no positivos o descripcion vacia")
    void agregarRecompensa_DatosInvalidos_LanzaExcepcion() {
        Recompensa sinPuntos = Recompensa.builder().puntos(null).descripcion("Bono").build();
        Recompensa puntosCero = Recompensa.builder().puntos(0).descripcion("Bono").build();
        Recompensa puntosNegativos = Recompensa.builder().puntos(-10).descripcion("Bono").build();
        Recompensa sinDescripcion = Recompensa.builder().puntos(50).descripcion("   ").build();
        Recompensa descripcionNula = Recompensa.builder().puntos(50).descripcion(null).build();

        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("puntos debe ser mayor a cero");
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, sinPuntos))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, puntosCero))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, puntosNegativos))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, sinDescripcion))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("descripcion");
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, descripcionNula))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(usuarioRepository, recompensaRepository);
    }

    @Test
    @DisplayName("agregarRecompensa lanza excepcion cuando el usuario no existe")
    void agregarRecompensa_UsuarioNoEncontrado_LanzaExcepcion() {
        Recompensa entrada = Recompensa.builder().puntos(50).descripcion("Bono").build();
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recompensaService.agregarRecompensa(99L, entrada))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuario no encontrado");
        verify(recompensaRepository, never()).save(any());
    }

    @Test
    @DisplayName("acumularPuntosPorCompra calcula 1 punto por cada $1.000 y aplica minimo de 10 puntos")
    void acumularPuntosPorCompra_CalculoProporcionalYMinimo() {
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

        Recompensa compraGrande = recompensaService.acumularPuntosPorCompra(cliente, new BigDecimal("45990"), 15L);
        Recompensa compraPequena = recompensaService.acumularPuntosPorCompra(cliente, new BigDecimal("3500"), null);

        assertThat(compraGrande.getPuntos()).isEqualTo(45);
        assertThat(compraGrande.getDescripcion()).isEqualTo("Puntos acumulados por compra #15");
        assertThat(compraGrande.getUsuario()).isEqualTo(cliente);
        assertThat(compraGrande.getFecha()).isNotNull();

        assertThat(compraPequena.getPuntos()).isEqualTo(10);
        assertThat(compraPequena.getDescripcion()).isEqualTo("Puntos acumulados por compra en tienda");
    }

    @Test
    @DisplayName("acumularPuntosPorCompra retorna null si usuario es nulo o monto es invalido")
    void acumularPuntosPorCompra_EntradasInvalidas_RetornaNull() {
        assertThat(recompensaService.acumularPuntosPorCompra(null, new BigDecimal("10000"), 1L)).isNull();
        assertThat(recompensaService.acumularPuntosPorCompra(cliente, null, 1L)).isNull();
        assertThat(recompensaService.acumularPuntosPorCompra(cliente, BigDecimal.ZERO, 1L)).isNull();
        assertThat(recompensaService.acumularPuntosPorCompra(cliente, new BigDecimal("-500"), 1L)).isNull();

        verifyNoInteractions(recompensaRepository);
    }

    @Test
    @DisplayName("acumularPuntosPorServicio guarda descripcion personalizada o por defecto y valida parametros")
    void acumularPuntosPorServicio_ExitosoYCasosLimite() {
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

        Recompensa conDetalle = recompensaService.acumularPuntosPorServicio(cliente, 50, "  Control anual  ");
        Recompensa sinDetalle = recompensaService.acumularPuntosPorServicio(cliente, 30, "   ");
        Recompensa detalleNulo = recompensaService.acumularPuntosPorServicio(cliente, 20, null);

        assertThat(conDetalle.getPuntos()).isEqualTo(50);
        assertThat(conDetalle.getDescripcion()).isEqualTo("Control anual");
        assertThat(sinDetalle.getDescripcion()).isEqualTo("Puntos acumulados por servicio veterinario");
        assertThat(detalleNulo.getDescripcion()).isEqualTo("Puntos acumulados por servicio veterinario");

        assertThat(recompensaService.acumularPuntosPorServicio(null, 50, "Control")).isNull();
        assertThat(recompensaService.acumularPuntosPorServicio(cliente, 0, "Control")).isNull();
        assertThat(recompensaService.acumularPuntosPorServicio(cliente, -10, "Control")).isNull();
    }

    @Test
    @DisplayName("obtenerSaldoPuntosPorUsuario suma acumulaciones, descuenta canjes e ignora puntos nulos")
    void obtenerSaldoPuntosPorUsuario_CalculaSaldoNeto() {
        when(usuarioRepository.existsById(1L)).thenReturn(true);
        when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(
                Recompensa.builder().id(1L).puntos(100).build(),
                Recompensa.builder().id(2L).puntos(50).build(),
                Recompensa.builder().id(3L).puntos(-40).build(),
                Recompensa.builder().id(4L).puntos(null).build()
        ));

        int saldo = recompensaService.obtenerSaldoPuntosPorUsuario(1L);

        assertThat(saldo).isEqualTo(110);
    }

    @Test
    @DisplayName("obtenerSaldoPuntosPorUsuario lanza excepcion si el usuario no existe")
    void obtenerSaldoPuntosPorUsuario_UsuarioNoExiste_LanzaExcepcion() {
        when(usuarioRepository.existsById(404L)).thenReturn(false);

        assertThatThrownBy(() -> recompensaService.obtenerSaldoPuntosPorUsuario(404L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuario no encontrado");
    }

    @Test
    @DisplayName("canjearPuntos descuenta saldo mediante movimiento negativo y soporta descripcion por defecto")
    void canjearPuntos_Exitoso() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(
                Recompensa.builder().puntos(200).build(),
                Recompensa.builder().puntos(null).build()
        ));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

        Recompensa canjeConDetalle = recompensaService.canjearPuntos(1L, 80, "  Descuento vacuna  ");
        Recompensa canjeSinDetalle = recompensaService.canjearPuntos(1L, 50, "  ");
        Recompensa canjeDetalleNulo = recompensaService.canjearPuntos(1L, 20, null);

        assertThat(canjeConDetalle.getPuntos()).isEqualTo(-80);
        assertThat(canjeConDetalle.getDescripcion()).isEqualTo("Canje: Descuento vacuna");
        assertThat(canjeSinDetalle.getPuntos()).isEqualTo(-50);
        assertThat(canjeSinDetalle.getDescripcion()).isEqualTo("Canje de puntos de fidelizacion");
        assertThat(canjeDetalleNulo.getDescripcion()).isEqualTo("Canje de puntos de fidelizacion");
    }

    @Test
    @DisplayName("canjearPuntos rechaza puntos invalidos, usuario inexistente o saldo insuficiente")
    void canjearPuntos_ErroresYLimites() {
        assertThatThrownBy(() -> recompensaService.canjearPuntos(1L, null, "Premio"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mayores a cero");
        assertThatThrownBy(() -> recompensaService.canjearPuntos(1L, 0, "Premio"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recompensaService.canjearPuntos(1L, -5, "Premio"))
                .isInstanceOf(IllegalArgumentException.class);

        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> recompensaService.canjearPuntos(99L, 50, "Premio"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuario no encontrado");

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(
                Recompensa.builder().puntos(40).build()
        ));

        assertThatThrownBy(() -> recompensaService.canjearPuntos(1L, 100, "Premio"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Saldo de puntos insuficiente");

        verify(recompensaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Consulta individual, listados y eliminacion delegan correctamente en RecompensaRepository")
    void consultasYEliminacion() {
        Recompensa r1 = Recompensa.builder().id(1L).puntos(100).usuario(cliente).build();
        when(recompensaRepository.findById(1L)).thenReturn(Optional.of(r1));
        when(recompensaRepository.findById(404L)).thenReturn(Optional.empty());
        when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(r1));
        when(recompensaRepository.findAll()).thenReturn(List.of(r1));

        assertThat(recompensaService.obtenerRecompensaPorId(1L)).contains(r1);
        assertThat(recompensaService.obtenerRecompensaPorId(404L)).isEmpty();
        assertThat(recompensaService.listarRecompensasPorUsuario(1L)).containsExactly(r1);
        assertThat(recompensaService.listarTodasLasRecompensas()).containsExactly(r1);

        recompensaService.eliminarRecompensa(1L);
        ArgumentCaptor<Long> idCaptor = ArgumentCaptor.forClass(Long.class);
        verify(recompensaRepository).deleteById(idCaptor.capture());
        assertThat(idCaptor.getValue()).isEqualTo(1L);
    }
}
