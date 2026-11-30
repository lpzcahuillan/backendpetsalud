package com.petsalud.backendpetsalud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.entity.Mascota;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.JwtAuthenticationFilter;
import com.petsalud.backendpetsalud.security.SecurityAuditService;
import com.petsalud.backendpetsalud.security.UsuarioSecurity;
import com.petsalud.backendpetsalud.service.MascotaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false) // Los test de seguridad están en su propia clase
@WebMvcTest(MascotaController.class)
@Import(MascotaController.class)
@DisplayName("Pruebas de lógica de Mascota Controller")
public class MascotaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MascotaService mascotaService;

    @MockBean
    private SecurityAuditService securityAuditService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean(name = "seguridadUsuario")
    private UsuarioSecurity usuarioSecurity;

    // Variables para setear datos del @BeforeEach
    private Mascota mascota1;
    private Mascota mascota2;
    private Usuario cliente1;


    @BeforeEach
    void setUpDatos() {
        //CONFIGURACION DE USUARIO Y MASCOTAS
        cliente1 = new Usuario();
        cliente1.setId(1L);
        cliente1.setRol(Rol.CLIENTE);

        mascota1 = Mascota.builder().id(1L).nombre("Pelusa").especie("Perro").raza("Bulldog")
                .fechaNacimiento(LocalDate.of(2025, 3, 12)).sexo("Masculino")
                .propietario(cliente1).build();

        mascota2 = Mascota.builder().id(2L).nombre("Gatuso").especie("Gato").raza("Egipcio")
                .fechaNacimiento(LocalDate.of(2023, 4, 30)).sexo("Femenino")
                .propietario(cliente1).build();
    }

    @Test
    @DisplayName("POST - Creación de mascotas HAPPY CASE")
    void registrarMascota_DebedevolverOk200()
            throws Exception {
        when(mascotaService.registrarMascota(any(Mascota.class), eq(1L)))
                .thenReturn(mascota1);

        mockMvc.perform(post("/api/mascotas/propietario/{propietarioId}", 1L)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(mascota1)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Pelusa"))
                .andExpect(jsonPath("$.especie").value("Perro"))
                .andExpect(jsonPath("$.raza").value("Bulldog"))
                .andExpect(jsonPath("$.sexo").value("Masculino"));
    }

    @Test
    @DisplayName("GET - Obtención de mascotas por ID - HAPPY CASE")
    void obtenerMascotasPorIdTest() throws Exception {
       when(mascotaService.obtenerMascotaPorId(1L)).thenReturn(Optional.of(mascota1));

       mockMvc.perform(get("/api/mascotas/{id}", 1L)
               .with(csrf())
               .contentType(MediaType.APPLICATION_JSON))
               .andExpect(status().isOk())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET - ID de mascota no existe")
    void obtenerMascotasIdInexistenteTest() throws Exception {
        when(mascotaService.obtenerMascotaPorId(3L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/mascotas/{id}", 3L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT - Actualización de mascota")
    void actualizarMascotaTest() throws Exception {
        Mascota mascotaActualizada = Mascota.builder()
                .id(1L)
                .nombre("Pelusa Actualizada")
                .especie("Perro")
                .raza("Pekines")
                .sexo("Femenino")
                .propietario(cliente1)
                .build();
        when(mascotaService.actualizarMascota(eq(1L), any(Mascota.class)))
                .thenReturn(mascotaActualizada);

        mockMvc.perform(put("/api/mascotas/{id}", 1L)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(mascotaActualizada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Pelusa Actualizada"))
                .andExpect(jsonPath("$.raza").value("Pekines"))
                .andExpect(jsonPath("$.sexo").value("Femenino"));
    }

    @Test
    @DisplayName("PUT - ID de mascota no existe")
    void actualizarMascotaNoExiste() throws Exception {
        Mascota mascotaActualizada = Mascota.builder()
                .nombre("Pelusa Actualizada")
                .especie("Perro")
                .raza("Pekines")
                .sexo("Femenino")
                .propietario(cliente1)
                .build();

        when(mascotaService.actualizarMascota(eq(3L), any(Mascota.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Mascota no encontrada"));

        mockMvc.perform(put("/api/mascotas/{id}", 3L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mascotaActualizada)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT - ID de la URL tiene prioridad sobre el body del JSON")
    void actualizarMascotaNoEnviarId() throws Exception {
        Mascota mascotaIdFalso = Mascota.builder()
                .id(2L)
                .nombre("Pelusa Actualizada")
                .especie("Perro")
                .build();

        when(mascotaService.actualizarMascota(eq(3L), any(Mascota.class)))
                .thenReturn(mascotaIdFalso);

        mockMvc.perform(put("/api/mascotas/{id}", 3L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mascotaIdFalso)))
                .andExpect(status().isOk());

        verify(mascotaService).actualizarMascota(eq(3L), any(Mascota.class));
    }

    @Test
    @DisplayName("DELETE - HAPPY CASE")
    void eliminarMascotaTest() throws Exception {
        mockMvc.perform(delete("/api/mascotas/{id}", 1L)
                .with(csrf()))
                .andExpect(status().isNoContent());
        verify(mascotaService).eliminarMascota(1L);
    }

    @Test
    @DisplayName("DELETE - ID no existe")
    void eliminarMascotaIdNoExiste() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Mascota no encontrada"))
                .when(mascotaService).eliminarMascota(3L);

        mockMvc.perform(delete("/api/mascotas/{id}", 3L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET - Obtener el propietario de la mascota HAPPY CASE")
    void listarMascotasPorPropietarioTest() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(eq(1L)))
                .thenReturn(List.of(mascota1, mascota2));

        mockMvc.perform(get("/api/mascotas/propietario/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[0].nombre").value("Pelusa"))
                .andExpect(jsonPath("$[1].nombre").value("Gatuso"));
    }

    @Test
    @DisplayName("GET - El propietario no existe")
    void listarMascotasPorPropietario_PropietarioNoExiste_DevuelveNotFound() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(3L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Propietario no encontrado"));

        mockMvc.perform(get("/api/mascotas/propietario/{id}", 3L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET - Lista del usuario no tiene mascotas")
    void listarMascotasPorPropietario_NoTieneMascotas_Devuelve200ConListaVacia() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(2L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/mascotas/propietario/{id}", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }


}
