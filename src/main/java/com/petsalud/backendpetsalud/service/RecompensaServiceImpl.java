package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Servicio del sistema de fidelizacion de Clinica PetSalud.
 * Permite acumular puntos manualmente o de forma automatica por compras y servicios,
 * consultar saldo disponible y realizar canjes de puntos.
 */
@Service
public class RecompensaServiceImpl implements RecompensaService {

    public static final int PUNTOS_POR_CITA_COMPLETADA = 50;
    private static final BigDecimal MONTO_POR_PUNTO = BigDecimal.valueOf(1000);
    private static final int PUNTOS_MINIMOS_COMPRA = 10;

    private final RecompensaRepository recompensaRepository;
    private final UsuarioRepository usuarioRepository;

    @Autowired
    public RecompensaServiceImpl(
            RecompensaRepository recompensaRepository,
            UsuarioRepository usuarioRepository) {
        this.recompensaRepository = recompensaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional
    public Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa) {
        if (recompensa == null || recompensa.getPuntos() == null || recompensa.getPuntos() <= 0) {
            throw new IllegalArgumentException("La cantidad de puntos debe ser mayor a cero");
        }
        if (recompensa.getDescripcion() == null || recompensa.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("La descripcion de la recompensa es obligatoria");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        recompensa.setUsuario(usuario);
        recompensa.setDescripcion(recompensa.getDescripcion().trim());
        recompensa.setFecha(LocalDateTime.now());

        return recompensaRepository.save(recompensa);
    }

    @Override
    @Transactional
    public Recompensa acumularPuntosPorCompra(Usuario usuario, BigDecimal totalCompra, Long ventaId) {
        if (usuario == null || totalCompra == null || totalCompra.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        int puntosCalculados = Math.max(
                totalCompra.divideToIntegralValue(MONTO_POR_PUNTO).intValue(),
                PUNTOS_MINIMOS_COMPRA
        );
        String descripcion = ventaId != null
                ? "Puntos acumulados por compra #" + ventaId
                : "Puntos acumulados por compra en tienda";

        Recompensa recompensa = Recompensa.builder()
                .usuario(usuario)
                .puntos(puntosCalculados)
                .descripcion(descripcion)
                .fecha(LocalDateTime.now())
                .build();
        return recompensaRepository.save(recompensa);
    }

    @Override
    @Transactional
    public Recompensa acumularPuntosPorServicio(Usuario usuario, int puntos, String descripcion) {
        if (usuario == null || puntos <= 0) {
            return null;
        }
        String detalle = (descripcion != null && !descripcion.isBlank())
                ? descripcion.trim()
                : "Puntos acumulados por servicio veterinario";

        Recompensa recompensa = Recompensa.builder()
                .usuario(usuario)
                .puntos(puntos)
                .descripcion(detalle)
                .fecha(LocalDateTime.now())
                .build();
        return recompensaRepository.save(recompensa);
    }

    @Override
    public int obtenerSaldoPuntosPorUsuario(Long usuarioId) {
        if (!usuarioRepository.existsById(usuarioId)) {
            throw new IllegalArgumentException("Usuario no encontrado");
        }
        return recompensaRepository.findByUsuarioId(usuarioId).stream()
                .map(Recompensa::getPuntos)
                .filter(puntos -> puntos != null)
                .mapToInt(Integer::intValue)
                .sum();
    }

    @Override
    @Transactional
    public Recompensa canjearPuntos(Long usuarioId, Integer puntos, String descripcion) {
        if (puntos == null || puntos <= 0) {
            throw new IllegalArgumentException("Los puntos a canjear deben ser mayores a cero");
        }
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        int saldoActual = recompensaRepository.findByUsuarioId(usuarioId).stream()
                .map(Recompensa::getPuntos)
                .filter(p -> p != null)
                .mapToInt(Integer::intValue)
                .sum();

        if (saldoActual < puntos) {
            throw new IllegalArgumentException(
                    "Saldo de puntos insuficiente. Disponible: " + saldoActual + ", solicitado: " + puntos);
        }

        String detalle = (descripcion != null && !descripcion.isBlank())
                ? "Canje: " + descripcion.trim()
                : "Canje de puntos de fidelizacion";

        Recompensa canje = Recompensa.builder()
                .usuario(usuario)
                .puntos(-puntos)
                .descripcion(detalle)
                .fecha(LocalDateTime.now())
                .build();
        return recompensaRepository.save(canje);
    }

    @Override
    public Optional<Recompensa> obtenerRecompensaPorId(Long id) {
        return recompensaRepository.findById(id);
    }

    @Override
    public List<Recompensa> listarRecompensasPorUsuario(Long usuarioId) {
        return recompensaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Recompensa> listarTodasLasRecompensas() {
        return recompensaRepository.findAll();
    }

    @Override
    public void eliminarRecompensa(Long id) {
        recompensaRepository.deleteById(id);
    }
}
