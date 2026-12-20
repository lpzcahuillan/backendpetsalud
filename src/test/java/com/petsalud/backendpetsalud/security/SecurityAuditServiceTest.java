package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.dto.EventoSeguridadDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Pruebas Unitarias - SecurityAuditService")
class SecurityAuditServiceTest {

    private SecurityAuditService auditService;

    @BeforeEach
    void setUp() {
        auditService = new SecurityAuditService();
        ReflectionTestUtils.setField(auditService, "maxIntentosFallidos", 3);
        ReflectionTestUtils.setField(auditService, "minutosBloqueo", 15);
    }

    @Test
    @DisplayName("registrarEvento almacena eventos en orden LIFO, aplica valores por defecto y limita a 200 registros")
    void registrarEvento_ValoresPorDefectoYLimiteMemoria() {
        auditService.registrarEvento("LOGIN_EXITOSO", null, null, "/api/auth/login", "Sesion ok");
        auditService.registrarEvento("ACCESO_DENEGADO", "cli@petsalud.cl", "127.0.0.1", "/api/reportes/demanda", "403");
        auditService.registrarEvento("TOKEN_INVALIDO", "ANONIMO", "10.0.0.5", "/api/productos", "Firma invalida");

        List<EventoSeguridadDTO> eventos = auditService.obtenerEventosRecientes();
        assertThat(eventos).hasSize(3);
        assertThat(eventos.get(0).getTipoEvento()).isEqualTo("TOKEN_INVALIDO");
        assertThat(eventos.get(2).getUsuario()).isEqualTo("ANONIMO");
        assertThat(eventos.get(2).getDireccionIp()).isEqualTo("DESCONOCIDA");

        // La lista expuesta debe ser inmodificable
        assertThatThrownBy(() -> eventos.add(EventoSeguridadDTO.builder().build()))
                .isInstanceOf(UnsupportedOperationException.class);

        // Superar el limite de 200 eventos en memoria recorta los mas antiguos
        for (int i = 0; i < 205; i++) {
            auditService.registrarEvento("EVENTO_INFO", "user" + i, "127.0.0.1", "/api/test", "detalle " + i);
        }
        List<EventoSeguridadDTO> acotados = auditService.obtenerEventosRecientes();
        assertThat(acotados).hasSize(200);
        assertThat(acotados.get(0).getUsuario()).isEqualTo("user204");
    }

    @Test
    @DisplayName("registrarIntentoFallido bloquea cuenta al alcanzar el umbral sin distinguir mayusculas y emite alerta")
    void registrarIntentoFallido_BloqueoFuerzaBruta() {
        assertThat(auditService.estaBloqueado(null)).isFalse();
        assertThat(auditService.estaBloqueado("usuario@petsalud.cl")).isFalse();

        // Email nulo no genera error ni eventos
        auditService.registrarIntentoFallido(null, "127.0.0.1");
        assertThat(auditService.obtenerEventosRecientes()).isEmpty();

        // Intento 1 y 2: aun no bloquea
        auditService.registrarIntentoFallido("Usuario@PetSalud.cl", "192.168.1.10");
        assertThat(auditService.estaBloqueado("usuario@petsalud.cl")).isFalse();

        auditService.registrarIntentoFallido("usuario@petsalud.cl", "192.168.1.10");
        assertThat(auditService.estaBloqueado("USUARIO@PETSALUD.CL")).isFalse();

        // Intento 3: alcanza maxIntentosFallidos (3) -> bloquea y registra ALERTA_FUERZA_BRUTA
        auditService.registrarIntentoFallido("USUARIO@petsalud.cl", "192.168.1.10");
        assertThat(auditService.estaBloqueado("usuario@petsalud.cl")).isTrue();

        List<EventoSeguridadDTO> eventos = auditService.obtenerEventosRecientes();
        assertThat(eventos.get(0).getTipoEvento()).isEqualTo("ALERTA_FUERZA_BRUTA");
        assertThat(eventos.get(1).getTipoEvento()).isEqualTo("LOGIN_FALLIDO");
    }

    @Test
    @DisplayName("estaBloqueado desbloquea automaticamente cuando expira el tiempo de bloqueo")
    void estaBloqueado_Expirado_SeLiberaAutomaticamente() {
        // Configurar bloqueo ya vencido (-1 minuto)
        ReflectionTestUtils.setField(auditService, "maxIntentosFallidos", 2);
        ReflectionTestUtils.setField(auditService, "minutosBloqueo", -1);

        auditService.registrarIntentoFallido("expirado@petsalud.cl", "127.0.0.1");
        auditService.registrarIntentoFallido("expirado@petsalud.cl", "127.0.0.1");

        assertThat(auditService.estaBloqueado("expirado@petsalud.cl")).isFalse();
    }

    @Test
    @DisplayName("limpiarIntentosFallidos libera cuenta bloqueada, registra LOGIN_EXITOSO y tolera email nulo")
    void limpiarIntentosFallidos_LiberaBloqueoYToleraNulo() {
        auditService.registrarIntentoFallido("cliente@petsalud.cl", "127.0.0.1");
        auditService.registrarIntentoFallido("cliente@petsalud.cl", "127.0.0.1");
        auditService.registrarIntentoFallido("cliente@petsalud.cl", "127.0.0.1");
        assertThat(auditService.estaBloqueado("cliente@petsalud.cl")).isTrue();

        auditService.limpiarIntentosFallidos("CLIENTE@petsalud.cl", "127.0.0.1");
        assertThat(auditService.estaBloqueado("cliente@petsalud.cl")).isFalse();
        assertThat(auditService.obtenerEventosRecientes().get(0).getTipoEvento()).isEqualTo("LOGIN_EXITOSO");

        auditService.limpiarIntentosFallidos(null, null);
        assertThat(auditService.obtenerEventosRecientes().get(0).getUsuario()).isEqualTo("ANONIMO");
        assertThat(auditService.obtenerEventosRecientes().get(0).getDireccionIp()).isEqualTo("DESCONOCIDA");
    }
}
