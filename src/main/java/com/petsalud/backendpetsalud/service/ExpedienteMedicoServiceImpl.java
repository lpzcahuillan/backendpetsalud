package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ExpedienteMedicoServiceImpl implements ExpedienteMedicoService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ExpedienteMedicoRepository expedienteMedicoRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;

    @Autowired
    public ExpedienteMedicoServiceImpl(
            ExpedienteMedicoRepository expedienteMedicoRepository,
            MascotaRepository mascotaRepository,
            UsuarioRepository usuarioRepository,
            NotificacionService notificacionService) {
        this.expedienteMedicoRepository = expedienteMedicoRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionService = notificacionService;
    }

    @Override
    @Transactional
    public ExpedienteMedico agregarRegistro(Long mascotaId, Long veterinarioId, ExpedienteMedico registro) {
        if (registro == null
                || registro.getDescripcion() == null || registro.getDescripcion().isBlank()
                || registro.getDiagnostico() == null || registro.getDiagnostico().isBlank()
                || registro.getTratamiento() == null || registro.getTratamiento().isBlank()) {
            throw new IllegalArgumentException(
                    "El expediente medico debe incluir descripcion, diagnostico y tratamiento");
        }

        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() -> new IllegalArgumentException("Mascota no encontrada"));

        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new IllegalArgumentException("Veterinario no encontrado"));

        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new IllegalArgumentException(
                    "Solo un usuario con rol VETERINARIO puede registrar un expediente medico");
        }

        registro.setMascota(mascota);
        registro.setVeterinario(veterinario);
        registro.setFecha(LocalDateTime.now());
        registro.setDescripcion(registro.getDescripcion().trim());
        registro.setDiagnostico(registro.getDiagnostico().trim());
        registro.setTratamiento(registro.getTratamiento().trim());
        if (registro.getVacunas() != null) {
            registro.setVacunas(registro.getVacunas().trim());
        }
        if (registro.getResultadosLaboratorio() != null) {
            registro.setResultadosLaboratorio(registro.getResultadosLaboratorio().trim());
        }

        ExpedienteMedico guardado = expedienteMedicoRepository.save(registro);

        // Automatizar recordatorios de control medico, vacunas o desparasitaciones
        if (notificacionService != null && mascota.getPropietario() != null) {
            generarRecordatorioClinicoSiCorresponde(mascota, registro);
        }

        return guardado;
    }

    private void generarRecordatorioClinicoSiCorresponde(Mascota mascota, ExpedienteMedico registro) {
        if (registro.getProximaFechaControl() != null) {
            String mensaje = "Recordatorio de control medico para " + mascota.getNombre()
                    + " programado para el " + registro.getProximaFechaControl().format(FORMATO_FECHA)
                    + " (Tratamiento: " + registro.getTratamiento() + ").";
            notificacionService.crearRecordatorioSalud(mascota.getPropietario(), mensaje);
            return;
        }

        boolean tieneVacunas = registro.getVacunas() != null && !registro.getVacunas().isBlank();
        String textoClinico = (registro.getDescripcion() + " " + registro.getTratamiento()).toLowerCase(Locale.ROOT);
        boolean requiereSeguimientoPreventivo = tieneVacunas
                || textoClinico.contains("vacun")
                || textoClinico.contains("desparasit")
                || textoClinico.contains("control");

        if (requiereSeguimientoPreventivo) {
            String detalle = tieneVacunas ? registro.getVacunas() : registro.getTratamiento();
            String mensaje = "Recordatorio preventivo de salud para " + mascota.getNombre()
                    + ": mantener seguimiento de " + detalle + ".";
            notificacionService.crearRecordatorioSalud(mascota.getPropietario(), mensaje);
        }
    }

    @Override
    public Optional<ExpedienteMedico> obtenerRegistroPorId(Long id) {
        return expedienteMedicoRepository.findById(id);
    }

    @Override
    public List<ExpedienteMedico> listarRegistrosPorMascota(Long mascotaId) {
        return expedienteMedicoRepository.findByMascotaId(mascotaId);
    }

    @Override
    public List<ExpedienteMedico> listarTodosLosRegistros() {
        return expedienteMedicoRepository.findAll();
    }

    @Override
    public void eliminarRegistro(Long id) {
        if (!expedienteMedicoRepository.existsById(id)) {
            throw new IllegalArgumentException("Expediente medico no encontrado");
        }
        expedienteMedicoRepository.deleteById(id);
    }
}
