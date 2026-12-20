package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - NotificacionServiceImpl")
class NotificacionServiceImplTest {

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CitaRepository citaRepository;

    @InjectMocks
    private NotificacionServiceImpl notificacionService;

    private Usuario cliente1;
    private Usuario cliente2;

    @BeforeEach
    void setUp() {
        cliente1 = Usuario.builder()
                .id(1L)
                .email("camila@petsalud.cl")
                .nombre("Camila")
                .rol(Rol.CLIENTE)
                .build();

        cliente2 = Usuario.builder()
                .id(2L)
                .email("pedro@petsalud.cl")
                .nombre("Pedro")
                .rol(Rol.CLIENTE)
                .build();
    }

    @Test
    @DisplayName("enviarNotificacion normaliza texto, asigna estado no leida y tipo por defecto si falta")
    void enviarNotificacion_ExitosoYTipoPorDefecto() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente1));
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Notificacion conTipo = Notificacion.builder()
                .mensaje("  Descuento en vacunas  ")
                .tipo("  Promocion  ")
                .build();
        Notificacion sinTipo = Notificacion.builder()
                .mensaje("  Control preventivo  ")
                .tipo("   ")
                .build();
        Notificacion tipoNulo = Notificacion.builder()
                .mensaje("Desparasitacion mensual")
                .tipo(null)
                .build();

        Notificacion r1 = notificacionService.enviarNotificacion(1L, conTipo);
        Notificacion r2 = notificacionService.enviarNotificacion(1L, sinTipo);
        Notificacion r3 = notificacionService.enviarNotificacion(1L, tipoNulo);

        assertThat(r1.getMensaje()).isEqualTo("Descuento en vacunas");
        assertThat(r1.getTipo()).isEqualTo("Promocion");
        assertThat(r1.getLeida()).isFalse();
        assertThat(r1.getFecha()).isNotNull();
        assertThat(r1.getUsuario()).isEqualTo(cliente1);

        assertThat(r2.getTipo()).isEqualTo(NotificacionServiceImpl.TIPO_RECORDATORIO);
        assertThat(r3.getTipo()).isEqualTo(NotificacionServiceImpl.TIPO_RECORDATORIO);
    }

    @Test
    @DisplayName("enviarNotificacion rechaza mensaje vacio/nulo o usuario inexistente")
    void enviarNotificacion_Errores() {
        Notificacion sinMensaje = Notificacion.builder().mensaje("  ").build();
        Notificacion mensajeNulo = Notificacion.builder().mensaje(null).build();

        assertThatThrownBy(() -> notificacionService.enviarNotificacion(1L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mensaje");
        assertThatThrownBy(() -> notificacionService.enviarNotificacion(1L, sinMensaje))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> notificacionService.enviarNotificacion(1L, mensajeNulo))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(usuarioRepository, notificacionRepository);

        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        Notificacion valida = Notificacion.builder().mensaje("Aviso").build();
        assertThatThrownBy(() -> notificacionService.enviarNotificacion(99L, valida))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuario no encontrado");
        verify(notificacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("crearRecordatorioSalud crea recordatorio idempotente y evita duplicados o datos invalidos")
    void crearRecordatorioSalud_IdempotenteYValidaciones() {
        when(notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(
                1L, NotificacionServiceImpl.TIPO_RECORDATORIO, "Vacuna anual"))
                .thenReturn(false)
                .thenReturn(true);
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Notificacion primero = notificacionService.crearRecordatorioSalud(cliente1, "  Vacuna anual  ");
        Notificacion duplicado = notificacionService.crearRecordatorioSalud(cliente1, "Vacuna anual");

        assertThat(primero).isNotNull();
        assertThat(primero.getTipo()).isEqualTo(NotificacionServiceImpl.TIPO_RECORDATORIO);
        assertThat(primero.getMensaje()).isEqualTo("Vacuna anual");
        assertThat(primero.getLeida()).isFalse();
        assertThat(duplicado).isNull();
        verify(notificacionRepository, times(1)).save(any(Notificacion.class));

        assertThat(notificacionService.crearRecordatorioSalud(null, "Aviso")).isNull();
        assertThat(notificacionService.crearRecordatorioSalud(Usuario.builder().build(), "Aviso")).isNull();
        assertThat(notificacionService.crearRecordatorioSalud(cliente1, null)).isNull();
        assertThat(notificacionService.crearRecordatorioSalud(cliente1, "   ")).isNull();
    }

    @Test
    @DisplayName("enviarCampanaAClientes difunde notificacion a todos los CLIENTE con tipo por defecto si falta")
    void enviarCampanaAClientes_ExitosoYValidaciones() {
        when(usuarioRepository.findByRol(Rol.CLIENTE)).thenReturn(List.of(cliente1, cliente2));
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Notificacion> adopcion = notificacionService.enviarCampanaAClientes(
                "  Adopcion  ", "  Jornada de adopcion este sabado  ");
        List<Notificacion> promocionDefecto = notificacionService.enviarCampanaAClientes(
                " ", "20% descuento en Royal Canin");
        List<Notificacion> promocionTipoNulo = notificacionService.enviarCampanaAClientes(
                null, "Evento solidario");

        assertThat(adopcion).hasSize(2);
        assertThat(adopcion).allSatisfy(n -> {
            assertThat(n.getTipo()).isEqualTo("Adopcion");
            assertThat(n.getMensaje()).isEqualTo("Jornada de adopcion este sabado");
            assertThat(n.getLeida()).isFalse();
        });
        assertThat(promocionDefecto).allSatisfy(n ->
                assertThat(n.getTipo()).isEqualTo(NotificacionServiceImpl.TIPO_PROMOCION));
        assertThat(promocionTipoNulo).allSatisfy(n ->
                assertThat(n.getTipo()).isEqualTo(NotificacionServiceImpl.TIPO_PROMOCION));

        assertThatThrownBy(() -> notificacionService.enviarCampanaAClientes("Promocion", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mensaje de la campana");
        assertThatThrownBy(() -> notificacionService.enviarCampanaAClientes("Promocion", "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("generarRecordatoriosCitasProximas procesa citas agendadas validas y omite incompletas o duplicadas")
    void generarRecordatoriosCitasProximas_ExitosoYCasosLimite() {
        Mascota copito = Mascota.builder().id(10L).nombre("Copito").propietario(cliente1).build();
        Mascota luna = Mascota.builder().id(11L).nombre("Luna").propietario(cliente2).build();
        Mascota sinDueno = Mascota.builder().id(12L).nombre("SinDueno").build();

        LocalDateTime fechaCita = LocalDateTime.of(2026, 12, 22, 10, 30);

        Cita citaValida = Cita.builder()
                .id(1L).mascota(copito).fechaHora(fechaCita).motivo("Vacunacion").estado("Agendada").build();
        Cita citaSinFechaNiMotivo = Cita.builder()
                .id(2L).mascota(luna).fechaHora(null).motivo(null).estado("Agendada").build();
        Cita citaSinMascota = Cita.builder()
                .id(3L).mascota(null).fechaHora(fechaCita).estado("Agendada").build();
        Cita citaSinPropietario = Cita.builder()
                .id(4L).mascota(sinDueno).fechaHora(fechaCita).estado("Agendada").build();

        when(citaRepository.findByEstadoAndFechaHoraBetween(
                eq(CitaServiceImpl.ESTADO_AGENDADA), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(citaValida, citaSinFechaNiMotivo, citaSinMascota, citaSinPropietario));
        when(notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(eq(1L), any(), any()))
                .thenReturn(false);
        when(notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(eq(2L), any(), any()))
                .thenReturn(true); // Ya enviada previamente -> debe omitirse
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Notificacion> generadas = notificacionService.generarRecordatoriosCitasProximas(48);

        assertThat(generadas).hasSize(1);
        assertThat(generadas.get(0).getUsuario()).isEqualTo(cliente1);
        assertThat(generadas.get(0).getMensaje()).contains("Copito", "22/12/2026 10:30", "Vacunacion");
    }

    @Test
    @DisplayName("generarRecordatoriosCitasProximas rechaza horas de anticipacion menores o iguales a cero")
    void generarRecordatoriosCitasProximas_HorasInvalidas_LanzaExcepcion() {
        assertThatThrownBy(() -> notificacionService.generarRecordatoriosCitasProximas(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("horas de anticipacion");
        assertThatThrownBy(() -> notificacionService.generarRecordatoriosCitasProximas(-12))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(citaRepository, notificacionRepository);
    }

    @Test
    @DisplayName("Consultas, marcado como leida (existente e inexistente) y eliminacion")
    void consultasMarcadoYEliminacion() {
        Notificacion notif = Notificacion.builder().id(5L).usuario(cliente1).leida(false).mensaje("Hola").build();

        when(notificacionRepository.findById(5L)).thenReturn(Optional.of(notif));
        when(notificacionRepository.findById(404L)).thenReturn(Optional.empty());
        when(notificacionRepository.findByUsuarioId(1L)).thenReturn(List.of(notif));
        when(notificacionRepository.findByLeidaFalseAndUsuarioId(1L)).thenReturn(Collections.singletonList(notif));

        assertThat(notificacionService.obtenerNotificacionPorId(5L)).contains(notif);
        assertThat(notificacionService.obtenerNotificacionPorId(404L)).isEmpty();
        assertThat(notificacionService.listarNotificacionesPorUsuario(1L)).containsExactly(notif);
        assertThat(notificacionService.listarNotificacionesNoLeidas(1L)).containsExactly(notif);

        notificacionService.marcarComoLeida(5L);
        assertThat(notif.getLeida()).isTrue();
        verify(notificacionRepository).save(notif);

        notificacionService.marcarComoLeida(404L);
        verify(notificacionRepository, times(1)).save(any());

        notificacionService.eliminarNotificacion(5L);
        verify(notificacionRepository).deleteById(5L);
    }
}
