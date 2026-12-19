package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Servicio de notificaciones, campanas promocionales/adopcion y automatizacion
 * de recordatorios de salud veterinaria para Clinica PetSalud.
 */
@Service
public class NotificacionServiceImpl implements NotificacionService {

    public static final String TIPO_RECORDATORIO = "Recordatorio";
    public static final String TIPO_PROMOCION = "Promocion";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;

    @Autowired
    public NotificacionServiceImpl(
            NotificacionRepository notificacionRepository,
            UsuarioRepository usuarioRepository,
            CitaRepository citaRepository) {
        this.notificacionRepository = notificacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
    }

    @Override
    @Transactional
    public Notificacion enviarNotificacion(Long usuarioId, Notificacion notificacion) {
        if (notificacion == null || notificacion.getMensaje() == null || notificacion.getMensaje().isBlank()) {
            throw new IllegalArgumentException("El mensaje de la notificacion es obligatorio");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        String tipo = (notificacion.getTipo() != null && !notificacion.getTipo().isBlank())
                ? notificacion.getTipo().trim()
                : TIPO_RECORDATORIO;

        notificacion.setUsuario(usuario);
        notificacion.setMensaje(notificacion.getMensaje().trim());
        notificacion.setTipo(tipo);
        notificacion.setFecha(LocalDateTime.now());
        notificacion.setLeida(false);

        return notificacionRepository.save(notificacion);
    }

    @Override
    @Transactional
    public Notificacion crearRecordatorioSalud(Usuario usuario, String mensaje) {
        if (usuario == null || usuario.getId() == null || mensaje == null || mensaje.isBlank()) {
            return null;
        }
        String mensajeLimpio = mensaje.trim();
        if (notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(
                usuario.getId(), TIPO_RECORDATORIO, mensajeLimpio)) {
            return null;
        }

        Notificacion recordatorio = Notificacion.builder()
                .usuario(usuario)
                .tipo(TIPO_RECORDATORIO)
                .mensaje(mensajeLimpio)
                .fecha(LocalDateTime.now())
                .leida(false)
                .build();
        return notificacionRepository.save(recordatorio);
    }

    @Override
    @Transactional
    public List<Notificacion> enviarCampanaAClientes(String tipo, String mensaje) {
        if (mensaje == null || mensaje.isBlank()) {
            throw new IllegalArgumentException("El mensaje de la campana es obligatorio");
        }
        String tipoCampana = (tipo != null && !tipo.isBlank()) ? tipo.trim() : TIPO_PROMOCION;
        String mensajeLimpio = mensaje.trim();

        List<Usuario> clientes = usuarioRepository.findByRol(Rol.CLIENTE);
        List<Notificacion> enviadas = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now();

        for (Usuario cliente : clientes) {
            Notificacion notificacion = Notificacion.builder()
                    .usuario(cliente)
                    .tipo(tipoCampana)
                    .mensaje(mensajeLimpio)
                    .fecha(ahora)
                    .leida(false)
                    .build();
            enviadas.add(notificacionRepository.save(notificacion));
        }
        return enviadas;
    }

    @Override
    @Transactional
    public List<Notificacion> generarRecordatoriosCitasProximas(int horasAnticipacion) {
        if (horasAnticipacion <= 0) {
            throw new IllegalArgumentException("Las horas de anticipacion deben ser mayores a cero");
        }

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime limite = ahora.plusHours(horasAnticipacion);

        List<Cita> citasProximas = citaRepository.findByEstadoAndFechaHoraBetween(
                CitaServiceImpl.ESTADO_AGENDADA, ahora, limite);

        List<Notificacion> generadas = new ArrayList<>();
        for (Cita cita : citasProximas) {
            if (cita.getMascota() == null || cita.getMascota().getPropietario() == null) {
                continue;
            }
            String nombreMascota = cita.getMascota().getNombre();
            String fechaTexto = cita.getFechaHora() != null
                    ? cita.getFechaHora().format(FORMATO_FECHA)
                    : "proxima fecha";
            String motivo = cita.getMotivo() != null ? cita.getMotivo() : "control veterinario";

            String mensaje = "Recordatorio de cita veterinaria para " + nombreMascota
                    + " el " + fechaTexto + " (Motivo: " + motivo + ").";

            Notificacion creada = crearRecordatorioSalud(cita.getMascota().getPropietario(), mensaje);
            if (creada != null) {
                generadas.add(creada);
            }
        }
        return generadas;
    }

    @Override
    public Optional<Notificacion> obtenerNotificacionPorId(Long id) {
        return notificacionRepository.findById(id);
    }

    @Override
    public List<Notificacion> listarNotificacionesPorUsuario(Long usuarioId) {
        return notificacionRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Notificacion> listarNotificacionesNoLeidas(Long usuarioId) {
        return notificacionRepository.findByLeidaFalseAndUsuarioId(usuarioId);
    }

    @Override
    @Transactional
    public void marcarComoLeida(Long id) {
        notificacionRepository.findById(id).ifPresent(notificacion -> {
            notificacion.setLeida(true);
            notificacionRepository.save(notificacion);
        });
    }

    @Override
    public void eliminarNotificacion(Long id) {
        notificacionRepository.deleteById(id);
    }
}
