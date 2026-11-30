package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - MascotaServiceImpl (Lógica de Negocio)")
class MascotaServiceTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    private Usuario propietario;
    private Mascota mascota;

    @BeforeEach
    void setUp() {
        propietario = Usuario.builder()
                .id(1L)
                .nombre("Ana")
                .build();

        mascota = Mascota.builder()
                .id(1L)
                .nombre("Pelusa")
                .especie("Perro")
                .raza("Bulldog")
                .fechaNacimiento(LocalDate.of(2023, 3, 12))
                .sexo("Masculino")
                .build();
    }

    @Test
    @DisplayName("Registrar Mascota: Happy Path - Guarda y retorna la mascota")
    void registrarMascota_HappyPath() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));
        when(mascotaRepository.save(any(Mascota.class))).thenReturn(mascota);

        Mascota resultado = mascotaService.registrarMascota(mascota, 1L);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getPropietario().getId()).isEqualTo(1L);
        verify(mascotaRepository).save(any(Mascota.class));
    }

    @Test
    @DisplayName("Registrar Mascota: Nombre vacío lanza IllegalArgumentException")
    void registrarMascota_NombreVacio_LanzaExcepcion() {
        mascota.setNombre("   "); // Nombre en blanco

        assertThatThrownBy(() -> mascotaService.registrarMascota(mascota, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("obligatorios");

        verifyNoInteractions(mascotaRepository);
    }

    @Test
    @DisplayName("Registrar Mascota: Fecha futura lanza IllegalArgumentException")
    void registrarMascota_FechaFutura_LanzaExcepcion() {
        mascota.setFechaNacimiento(LocalDate.now().plusDays(1)); // Fecha en el futuro

        assertThatThrownBy(() -> mascotaService.registrarMascota(mascota, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no puede ser futura");

        verifyNoInteractions(usuarioRepository, mascotaRepository);
    }

    @Test
    @DisplayName("Registrar Mascota: Propietario no existe lanza IllegalArgumentException")
    void registrarMascota_PropietarioNoExiste_LanzaExcepcion() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mascotaService.registrarMascota(mascota, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Propietario no encontrado");

        verifyNoInteractions(mascotaRepository);
    }

    @Test
    @DisplayName("Obtener Mascota: Retorna el Optional del repositorio")
    void obtenerMascotaPorId_HappyPath() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));

        Optional<Mascota> resultado = mascotaService.obtenerMascotaPorId(1L);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().getNombre()).isEqualTo("Pelusa");
        verify(mascotaRepository).findById(1L);
    }

    @Test
    @DisplayName("Actualizar Mascota: Happy Path - Modifica y guarda")
    void actualizarMascota_HappyPath() {
        Mascota mascotaActualizada = Mascota.builder()
                .nombre("Pelusa Actualizada")
                .especie("Perro")
                .build();

        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(mascotaRepository.save(any(Mascota.class))).thenReturn(mascota);

        Mascota resultado = mascotaService.actualizarMascota(1L, mascotaActualizada);

        assertThat(resultado.getNombre()).isEqualTo("Pelusa Actualizada");
        verify(mascotaRepository).save(any(Mascota.class));
    }

    @Test
    @DisplayName("Actualizar Mascota: ID no existe lanza ResponseStatusException 404")
    void actualizarMascota_NoExiste_Lanza404() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mascotaService.actualizarMascota(99L, mascota))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("status").isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Eliminar Mascota: Happy Path - Elimina correctamente")
    void eliminarMascota_HappyPath() {
        when(mascotaRepository.existsById(1L)).thenReturn(true);

        mascotaService.eliminarMascota(1L);

        verify(mascotaRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Eliminar Mascota: ID no existe lanza ResponseStatusException 404")
    void eliminarMascota_NoExiste_Lanza404() {
        when(mascotaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> mascotaService.eliminarMascota(99L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("status").isEqualTo(HttpStatus.NOT_FOUND);

        verify(mascotaRepository, never()).deleteById(any());
    }
}