package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Componente auxiliar de autorizacion a nivel de objeto (prevencion de IDOR)
 * para garantizar que un CLIENTE solo acceda a sus propios datos personales,
 * mascotas, citas, expedientes medicos, ventas, notificaciones y recompensas.
 */
@Component("seguridadUsuario")
public class UsuarioSecurity {

    private final MascotaRepository mascotaRepository;
    private final CitaRepository citaRepository;
    private final ExpedienteMedicoRepository expedienteMedicoRepository;
    private final VentaRepository ventaRepository;
    private final NotificacionRepository notificacionRepository;
    private final RecompensaRepository recompensaRepository;

    @Autowired
    public UsuarioSecurity(
            MascotaRepository mascotaRepository,
            CitaRepository citaRepository,
            ExpedienteMedicoRepository expedienteMedicoRepository,
            VentaRepository ventaRepository,
            NotificacionRepository notificacionRepository,
            RecompensaRepository recompensaRepository) {
        this.mascotaRepository = mascotaRepository;
        this.citaRepository = citaRepository;
        this.expedienteMedicoRepository = expedienteMedicoRepository;
        this.ventaRepository = ventaRepository;
        this.notificacionRepository = notificacionRepository;
        this.recompensaRepository = recompensaRepository;
    }

    public boolean esPropioUsuario(Authentication authentication, Long usuarioId) {
        Long authUserId = extraerUsuarioId(authentication);
        return authUserId != null && usuarioId != null && usuarioId.equals(authUserId);
    }

    public boolean esPropietarioDeMascota(Authentication authentication, Long mascotaId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || mascotaId == null) {
            return false;
        }
        return mascotaRepository.findById(mascotaId)
                .map(mascota -> mascota.getPropietario() != null
                        && authUserId.equals(mascota.getPropietario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeCita(Authentication authentication, Long citaId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || citaId == null) {
            return false;
        }
        return citaRepository.findById(citaId)
                .map(cita -> cita.getMascota() != null
                        && cita.getMascota().getPropietario() != null
                        && authUserId.equals(cita.getMascota().getPropietario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeExpediente(Authentication authentication, Long expedienteId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || expedienteId == null) {
            return false;
        }
        return expedienteMedicoRepository.findById(expedienteId)
                .map(expediente -> expediente.getMascota() != null
                        && expediente.getMascota().getPropietario() != null
                        && authUserId.equals(expediente.getMascota().getPropietario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeVenta(Authentication authentication, Long ventaId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || ventaId == null) {
            return false;
        }
        return ventaRepository.findById(ventaId)
                .map(venta -> venta.getUsuario() != null
                        && authUserId.equals(venta.getUsuario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeNotificacion(Authentication authentication, Long notificacionId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || notificacionId == null || notificacionRepository == null) {
            return false;
        }
        return notificacionRepository.findById(notificacionId)
                .map(notificacion -> notificacion.getUsuario() != null
                        && authUserId.equals(notificacion.getUsuario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeRecompensa(Authentication authentication, Long recompensaId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || recompensaId == null || recompensaRepository == null) {
            return false;
        }
        return recompensaRepository.findById(recompensaId)
                .map(recompensa -> recompensa.getUsuario() != null
                        && authUserId.equals(recompensa.getUsuario().getId()))
                .orElse(false);
    }

    private Long extraerUsuarioId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UsuarioDetails usuarioDetails) {
            return usuarioDetails.getId();
        }
        return null;
    }
}
