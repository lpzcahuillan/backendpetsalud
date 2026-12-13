package com.petsalud.backendpetsalud;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Pruebas de Integracion - OpenAPI (OAS/Swagger UI) y HATEOAS (HAL)")
class OpenApiAndHateoasIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private RecompensaRepository recompensaRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario cliente;
    private Usuario veterinario;
    private Usuario gerente;
    private Mascota mascota;
    private Producto producto;

    @BeforeEach
    void setUp() {
        ventaRepository.deleteAll();
        recompensaRepository.deleteAll();
        notificacionRepository.deleteAll();
        expedienteMedicoRepository.deleteAll();
        citaRepository.deleteAll();
        mascotaRepository.deleteAll();
        productoRepository.deleteAll();
        usuarioRepository.deleteAll();

        cliente = crearUsuario("cli.hateoas@petsalud.cl", "Clave1234!", "Ana", Rol.CLIENTE);
        veterinario = crearUsuario("vet.hateoas@petsalud.cl", "Clave1234!", "Dra. Sofia", Rol.VETERINARIO);
        gerente = crearUsuario("ger.hateoas@petsalud.cl", "Clave1234!", "Carlos", Rol.GERENTE);

        mascota = mascotaRepository.save(Mascota.builder()
                .nombre("Copito")
                .especie("Canino")
                .raza("Poodle")
                .fechaNacimiento(LocalDate.of(2022, 5, 14))
                .sexo("Macho")
                .propietario(cliente)
                .build());

        producto = productoRepository.save(Producto.builder()
                .nombre("Alimento Premium 10kg")
                .descripcion("Alimento balanceado")
                .precio(new BigDecimal("35000"))
                .stock(10)
                .categoria("Alimentos")
                .build());
    }

    private Usuario crearUsuario(String email, String rawPassword, String nombre, Rol rol) {
        return usuarioRepository.save(Usuario.builder()
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .nombre(nombre)
                .apellido("PetSalud")
                .rol(rol)
                .build());
    }

    private String obtenerToken(String email, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("1. /v3/api-docs expone contrato OpenAPI 3 valido con esquema Bearer JWT y rutas principales")
    void openApiJsonDisponibleYValido() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi", startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("API REST Clinica Veterinaria PetSalud"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths['/api/citas']").exists())
                .andExpect(jsonPath("$.paths['/api/citas'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/citas/{id}']").exists())
                .andExpect(jsonPath("$.paths['/api/expedientes']").exists())
                .andExpect(jsonPath("$.paths['/api/expedientes'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/mascotas']").exists())
                .andExpect(jsonPath("$.paths['/api/mascotas'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/productos']").exists())
                .andExpect(jsonPath("$.paths['/api/ventas']").exists())
                .andExpect(jsonPath("$.paths['/api/recompensas']").exists())
                .andExpect(jsonPath("$.paths['/api/recompensas'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/registro'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/usuarios/registro'].post.responses['401']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/usuarios/registro'].post.responses['403']").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.AuthResponse").exists());
    }

    @Test
    @DisplayName("2. Swagger UI accesible publicamente sin requerir autenticacion previa")
    void swaggerUiAccesiblePublicamente() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("3. HATEOAS dinamico en Cita y ExpedienteMedico: enlaces a mascota, historial y transiciones de estado")
    void hateoasEnCitasYExpedientes() throws Exception {
        String tokenVet = obtenerToken("vet.hateoas@petsalud.cl", "Clave1234!");
        String fechaIso = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        // Cita Agendada incluye enlaces hacia mascota, expedientes, veterinario y acciones completar/cancelar
        MvcResult citaResult = mockMvc.perform(post("/api/citas")
                        .param("mascotaId", mascota.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .param("fechaHora", fechaIso)
                        .param("motivo", "Control general")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", containsString("/api/citas/")))
                .andExpect(jsonPath("$._links.citas.href", containsString("/api/citas")))
                .andExpect(jsonPath("$._links.mascota.href", containsString("/api/mascotas/" + mascota.getId())))
                .andExpect(jsonPath("$._links.expedientes-mascota.href",
                        containsString("/api/expedientes/mascota/" + mascota.getId())))
                .andExpect(jsonPath("$._links.veterinario.href",
                        containsString("/api/usuarios/" + veterinario.getId())))
                .andExpect(jsonPath("$._links.completar.href", containsString("estado=Completada")))
                .andExpect(jsonPath("$._links.cancelar.href", containsString("/api/citas/")))
                .andReturn();
        Long citaId = objectMapper.readTree(citaResult.getResponse().getContentAsString()).get("id").asLong();

        // GET /api/citas devuelve CollectionModel con _embedded y _links
        mockMvc.perform(get("/api/citas")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citaList.length()").value(1))
                .andExpect(jsonPath("$._embedded.citaList[0]._links.self.href", containsString("/api/citas/" + citaId)))
                .andExpect(jsonPath("$._links.self.href", containsString("/api/citas")));

        // Al pasar a Completada, desaparecen los enlaces dinamicos completar y cancelar
        mockMvc.perform(put("/api/citas/" + citaId + "/estado")
                        .param("estado", "Completada")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"))
                .andExpect(jsonPath("$._links.completar").doesNotExist())
                .andExpect(jsonPath("$._links.cancelar").doesNotExist())
                .andExpect(jsonPath("$._links.self.href", containsString("/api/citas/" + citaId)));

        // ExpedienteMedico incluye enlaces hacia mascota, historial, citas y veterinario
        mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", mascota.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .header("Authorization", "Bearer " + tokenVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descripcion\":\"Revision\",\"diagnostico\":\"Sano\",\"tratamiento\":\"Vacuna\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", containsString("/api/expedientes/")))
                .andExpect(jsonPath("$._links.expedientes.href", containsString("/api/expedientes")))
                .andExpect(jsonPath("$._links.mascota.href", containsString("/api/mascotas/" + mascota.getId())))
                .andExpect(jsonPath("$._links.citas-mascota.href",
                        containsString("/api/citas/mascota/" + mascota.getId())))
                .andExpect(jsonPath("$._links.veterinario.href",
                        containsString("/api/usuarios/" + veterinario.getId())));

        mockMvc.perform(get("/api/expedientes")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedienteMedicoList.length()").value(1))
                .andExpect(jsonPath("$._links.self.href", containsString("/api/expedientes")));
    }

    @Test
    @DisplayName("4. HATEOAS en Mascota, Producto, Venta y Recompensa con enlaces entre recursos relacionados")
    void hateoasEnMascotaProductoVentaYRecompensa() throws Exception {
        String tokenGerente = obtenerToken("ger.hateoas@petsalud.cl", "Clave1234!");

        // Mascota
        mockMvc.perform(get("/api/mascotas")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotaList[0]._links.self.href",
                        containsString("/api/mascotas/" + mascota.getId())))
                .andExpect(jsonPath("$._embedded.mascotaList[0]._links.citas.href",
                        containsString("/api/citas/mascota/" + mascota.getId())))
                .andExpect(jsonPath("$._embedded.mascotaList[0]._links.expedientes.href",
                        containsString("/api/expedientes/mascota/" + mascota.getId())))
                .andExpect(jsonPath("$._embedded.mascotaList[0]._links.propietario.href",
                        containsString("/api/usuarios/" + cliente.getId())));

        // Producto
        mockMvc.perform(get("/api/productos/" + producto.getId())
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", containsString("/api/productos/" + producto.getId())))
                .andExpect(jsonPath("$._links.productos.href", containsString("/api/productos")))
                .andExpect(jsonPath("$._links.categoria.href", containsString("Alimentos")))
                .andExpect(jsonPath("$._links.stock-bajo.href", containsString("/api/productos/stock-bajo")));

        // Venta
        mockMvc.perform(post("/api/ventas")
                        .param("usuarioId", cliente.getId().toString())
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(producto.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", containsString("/api/ventas/")))
                .andExpect(jsonPath("$._links.cliente.href", containsString("/api/usuarios/" + cliente.getId())))
                .andExpect(jsonPath("$._links.ventas-usuario.href",
                        containsString("/api/ventas/usuario/" + cliente.getId())))
                .andExpect(jsonPath("$._links.recompensas-usuario.href",
                        containsString("/api/recompensas/usuario/" + cliente.getId())))
                .andExpect(jsonPath("$._links['producto-" + producto.getId() + "'].href",
                        containsString("/api/productos/" + producto.getId())));

        // Recompensa
        mockMvc.perform(post("/api/recompensas/usuario/" + cliente.getId())
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"puntos\":150,\"descripcion\":\"Compra alimento premium\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", containsString("/api/recompensas/")))
                .andExpect(jsonPath("$._links.recompensas.href", containsString("/api/recompensas")))
                .andExpect(jsonPath("$._links.usuario.href", containsString("/api/usuarios/" + cliente.getId())))
                .andExpect(jsonPath("$._links.ventas-usuario.href",
                        containsString("/api/ventas/usuario/" + cliente.getId())));

        mockMvc.perform(get("/api/recompensas")
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.recompensaList.length()").value(1))
                .andExpect(jsonPath("$._links.self.href", containsString("/api/recompensas")));
    }
}
