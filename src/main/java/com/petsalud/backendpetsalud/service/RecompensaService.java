package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RecompensaService {
    Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa);
    Recompensa acumularPuntosPorCompra(Usuario usuario, BigDecimal totalCompra, Long ventaId);
    Recompensa acumularPuntosPorServicio(Usuario usuario, int puntos, String descripcion);
    int obtenerSaldoPuntosPorUsuario(Long usuarioId);
    Recompensa canjearPuntos(Long usuarioId, Integer puntos, String descripcion);
    Optional<Recompensa> obtenerRecompensaPorId(Long id);
    List<Recompensa> listarRecompensasPorUsuario(Long usuarioId);
    List<Recompensa> listarTodasLasRecompensas();
    void eliminarRecompensa(Long id);
}
