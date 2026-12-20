package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceImplTest {

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CitaRepository citaRepository;

    @InjectMocks
    private NotificacionServiceImpl notificacionService;

    @Test
    void enviarNotificacion_valida_asignaDefaultsYGuarda() {
        Usuario usuario = crearUsuario(1L, Rol.CLIENTE);
        Notificacion notificacion = Notificacion.builder()
                .mensaje("  Control anual  ")
                .tipo("  ")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Notificacion guardada = notificacionService.enviarNotificacion(1L, notificacion);

        assertEquals(usuario, guardada.getUsuario());
        assertEquals("Control anual", guardada.getMensaje());
        assertEquals(NotificacionServiceImpl.TIPO_RECORDATORIO, guardada.getTipo());
        assertFalse(guardada.getLeida());
        assertNotNull(guardada.getFecha());
    }

    @Test
    void enviarNotificacion_conTipoExplicito_respetaTipo() {
        Usuario usuario = crearUsuario(2L, Rol.CLIENTE);
        Notificacion notificacion = Notificacion.builder()
                .mensaje("Descuento")
                .tipo("  Promocion  ")
                .build();

        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        Notificacion guardada = notificacionService.enviarNotificacion(2L, notificacion);

        assertEquals("Promocion", guardada.getTipo());
    }

    @Test
    void enviarNotificacion_invalidaOUsuarioInexistente_lanzaExcepcion() {
        assertThrows(IllegalArgumentException.class,
                () -> notificacionService.enviarNotificacion(1L, null));
        assertThrows(IllegalArgumentException.class,
                () -> notificacionService.enviarNotificacion(1L, Notificacion.builder().mensaje("  ").build()));

        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> notificacionService.enviarNotificacion(99L, Notificacion.builder().mensaje("Hola").build()));
    }

    @Test
    void crearRecordatorioSalud_cubreValidacionesYDuplicado() {
        assertNull(notificacionService.crearRecordatorioSalud(null, "Mensaje"));
        assertNull(notificacionService.crearRecordatorioSalud(new Usuario(), "Mensaje"));
        assertNull(notificacionService.crearRecordatorioSalud(crearUsuario(1L, Rol.CLIENTE), "   "));

        Usuario usuario = crearUsuario(1L, Rol.CLIENTE);
        when(notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(
                1L, NotificacionServiceImpl.TIPO_RECORDATORIO, "Vacuna"))
                .thenReturn(true);

        assertNull(notificacionService.crearRecordatorioSalud(usuario, "  Vacuna  "));
        verify(notificacionRepository, never()).save(any());
    }

    @Test
    void enviarCampanaAClientes_enviaATodosYUsaTipoPorDefecto() {
        Usuario c1 = crearUsuario(1L, Rol.CLIENTE);
        Usuario c2 = crearUsuario(2L, Rol.CLIENTE);

        when(usuarioRepository.findByRol(Rol.CLIENTE)).thenReturn(List.of(c1, c2));
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Notificacion> enviadas = notificacionService.enviarCampanaAClientes(" ", "  2x1 en baños  ");

        assertEquals(2, enviadas.size());
        assertEquals(NotificacionServiceImpl.TIPO_PROMOCION, enviadas.get(0).getTipo());
        assertEquals("2x1 en baños", enviadas.get(0).getMensaje());
        assertFalse(enviadas.get(0).getLeida());
        verify(notificacionRepository, times(2)).save(any(Notificacion.class));
    }

    @Test
    void enviarCampanaAClientes_conTipoYMnesajeVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> notificacionService.enviarCampanaAClientes("Adopcion", null));
        assertThrows(IllegalArgumentException.class,
                () -> notificacionService.enviarCampanaAClientes("Adopcion", "   "));

        Usuario c1 = crearUsuario(1L, Rol.CLIENTE);
        when(usuarioRepository.findByRol(Rol.CLIENTE)).thenReturn(List.of(c1));
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Notificacion> enviadas = notificacionService.enviarCampanaAClientes(" Adopcion ", "Jornada sábado");
        assertEquals("Adopcion", enviadas.get(0).getTipo());
    }

    @Test
    void generarRecordatoriosCitasProximas_cubreFiltrosDuplicadosYDefaults() {
        assertThrows(IllegalArgumentException.class,
                () -> notificacionService.generarRecordatoriosCitasProximas(0));

        Usuario dueno = crearUsuario(1L, Rol.CLIENTE);

        Mascota mascota1 = new Mascota();
        mascota1.setNombre("Toby");
        mascota1.setPropietario(dueno);

        Mascota mascotaSinDueno = new Mascota();
        mascotaSinDueno.setNombre("Luna");

        Cita sinMascota = new Cita();
        Cita sinPropietario = new Cita();
        sinPropietario.setMascota(mascotaSinDueno);

        Cita citaCompleta = new Cita();
        citaCompleta.setMascota(mascota1);
        citaCompleta.setFechaHora(LocalDateTime.of(2026, 12, 22, 10, 30));
        citaCompleta.setMotivo("Vacunación");

        Cita citaDefaults = new Cita();
        citaDefaults.setMascota(mascota1);

        Cita citaDuplicada = new Cita();
        citaDuplicada.setMascota(mascota1);
        citaDuplicada.setMotivo("Control repetido");

        when(citaRepository.findByEstadoAndFechaHoraBetween(
                eq(CitaServiceImpl.ESTADO_AGENDADA), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(sinMascota, sinPropietario, citaCompleta, citaDefaults, citaDuplicada));

        when(notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(eq(1L), anyString(), anyString()))
                .thenReturn(false, false, true);
        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Notificacion> generadas = notificacionService.generarRecordatoriosCitasProximas(48);

        assertEquals(2, generadas.size());
        assertTrue(generadas.get(0).getMensaje().contains("Toby"));
        assertTrue(generadas.get(0).getMensaje().contains("22/12/2026 10:30"));
        assertTrue(generadas.get(0).getMensaje().contains("Vacunación"));
        assertTrue(generadas.get(1).getMensaje().contains("proxima fecha"));
        assertTrue(generadas.get(1).getMensaje().contains("control veterinario"));
    }

    @Test
    void consultasYEliminacion_deleganEnRepositorio() {
        Notificacion n = Notificacion.builder().id(5L).mensaje("Test").build();

        when(notificacionRepository.findById(5L)).thenReturn(Optional.of(n));
        when(notificacionRepository.findByUsuarioId(1L)).thenReturn(List.of(n));
        when(notificacionRepository.findByLeidaFalseAndUsuarioId(1L)).thenReturn(List.of(n));

        assertTrue(notificacionService.obtenerNotificacionPorId(5L).isPresent());
        assertEquals(1, notificacionService.listarNotificacionesPorUsuario(1L).size());
        assertEquals(1, notificacionService.listarNotificacionesNoLeidas(1L).size());

        notificacionService.eliminarNotificacion(5L);
        verify(notificacionRepository).deleteById(5L);
    }

    @Test
    void marcarComoLeida_actualizaSiExisteYNoFallaSiNoExiste() {
        Notificacion n = Notificacion.builder().id(10L).leida(false).build();
        when(notificacionRepository.findById(10L)).thenReturn(Optional.of(n));
        when(notificacionRepository.findById(99L)).thenReturn(Optional.empty());

        notificacionService.marcarComoLeida(10L);
        assertTrue(n.getLeida());
        verify(notificacionRepository).save(n);

        notificacionService.marcarComoLeida(99L);
        verify(notificacionRepository, times(1)).save(any());
    }

    private Usuario crearUsuario(Long id, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setRol(rol);
        return usuario;
    }
}