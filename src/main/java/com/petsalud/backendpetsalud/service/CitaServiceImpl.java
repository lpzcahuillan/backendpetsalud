package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class CitaServiceImpl implements CitaService {

    public static final String ESTADO_AGENDADA = "Agendada";
    public static final String ESTADO_COMPLETADA = "Completada";
    public static final String ESTADO_CANCELADA = "Cancelada";

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            ESTADO_AGENDADA,
            ESTADO_COMPLETADA,
            ESTADO_CANCELADA
    );

    private final CitaRepository citaRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;
    private final RecompensaService recompensaService;

    @Autowired
    public CitaServiceImpl(
            CitaRepository citaRepository,
            MascotaRepository mascotaRepository,
            UsuarioRepository usuarioRepository,
            NotificacionService notificacionService,
            RecompensaService recompensaService) {
        this.citaRepository = citaRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionService = notificacionService;
        this.recompensaService = recompensaService;
    }

    @Override
    @Transactional
    public Cita agendarCita(Long mascotaId, Long veterinarioId, LocalDateTime fechaHora, String motivo) {
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora de la cita es obligatoria");
        }
        if (fechaHora.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("La fecha y hora de la cita no puede ser anterior a la actual");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de la cita es obligatorio");
        }

        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() -> new IllegalArgumentException("Mascota no encontrada"));

        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new IllegalArgumentException("Veterinario no encontrado"));

        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new IllegalArgumentException("El usuario asignado no tiene rol de veterinario");
        }

        if (citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(veterinarioId, fechaHora, ESTADO_CANCELADA)) {
            throw new IllegalArgumentException("El veterinario ya tiene una cita agendada en ese horario");
        }

        Cita cita = Cita.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(fechaHora)
                .motivo(motivo.trim())
                .estado(ESTADO_AGENDADA)
                .build();

        Cita citaGuardada = citaRepository.save(cita);

        // Enviar recordatorio automatico al propietario de la mascota
        if (notificacionService != null && mascota.getPropietario() != null) {
            String mensaje = "Recordatorio de cita veterinaria para " + mascota.getNombre()
                    + " el " + fechaHora.format(FORMATO_FECHA)
                    + " con " + veterinario.getNombre()
                    + " (Motivo: " + cita.getMotivo() + ").";
            notificacionService.crearRecordatorioSalud(mascota.getPropietario(), mensaje);
        }

        return citaGuardada;
    }

    @Override
    public Optional<Cita> obtenerCitaPorId(Long id) {
        return citaRepository.findById(id);
    }

    @Override
    @Transactional
    public Cita actualizarEstadoCita(Long id, String nuevoEstado) {
        if (nuevoEstado == null || !ESTADOS_VALIDOS.contains(nuevoEstado)) {
            throw new IllegalArgumentException(
                    "Estado de cita no valido. Estados permitidos: Agendada, Completada, Cancelada");
        }

        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));

        if (ESTADO_COMPLETADA.equals(cita.getEstado()) || ESTADO_CANCELADA.equals(cita.getEstado())) {
            throw new IllegalArgumentException("No se puede cambiar el estado de una cita " + cita.getEstado());
        }

        cita.setEstado(nuevoEstado);
        Cita actualizada = citaRepository.save(cita);

        // Acreditar puntos de fidelizacion al completar una atencion veterinaria
        if (ESTADO_COMPLETADA.equals(nuevoEstado)
                && recompensaService != null
                && cita.getMascota() != null
                && cita.getMascota().getPropietario() != null) {
            String descripcion = "Puntos por atencion veterinaria completada: "
                    + (cita.getMotivo() != null ? cita.getMotivo() : "Control clinico");
            recompensaService.acumularPuntosPorServicio(
                    cita.getMascota().getPropietario(),
                    RecompensaServiceImpl.PUNTOS_POR_CITA_COMPLETADA,
                    descripcion
            );
        }

        return actualizada;
    }

    @Override
    public void cancelarCita(Long id) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));

        if (ESTADO_COMPLETADA.equals(cita.getEstado())) {
            throw new IllegalArgumentException("No se puede cancelar una cita ya completada");
        }

        cita.setEstado(ESTADO_CANCELADA);
        citaRepository.save(cita);
    }

    @Override
    public List<Cita> listarCitasPorMascota(Long mascotaId) {
        return citaRepository.findByMascotaId(mascotaId);
    }

    @Override
    public List<Cita> listarCitasPorVeterinario(Long veterinarioId) {
        return citaRepository.findByVeterinarioId(veterinarioId);
    }

    @Override
    public List<Cita> listarCitasEntreFechas(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            throw new IllegalArgumentException("El rango de fechas indicado no es valido");
        }
        return citaRepository.findByFechaHoraBetween(inicio, fin);
    }

    @Override
    public List<Cita> listarTodasLasCitas() {
        return citaRepository.findAll();
    }

    @Override
    public boolean verificarDisponibilidadVeterinario(Long veterinarioId, LocalDateTime fechaHora) {
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora es obligatoria para consultar disponibilidad");
        }
        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new IllegalArgumentException("Veterinario no encontrado"));
        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new IllegalArgumentException("El usuario consultado no tiene rol de veterinario");
        }
        return !citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(
                veterinarioId, fechaHora, ESTADO_CANCELADA);
    }
}
