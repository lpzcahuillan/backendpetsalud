package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Pruebas Unitarias - JwtUtil")
class JwtUtilTest {

    private static final String BASE64_SECRET_256 =
            "UGV0U2FsdWRDbGluaWNhVmV0ZXJpbmFyaWFDaGlsZTIwMjZTZWN1cml0eVNlY3JldEtleTI1NkJpdHM=";

    private JwtUtil jwtUtil;
    private UsuarioDetails usuarioDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", BASE64_SECRET_256);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L);

        Usuario veterinario = Usuario.builder()
                .id(7L)
                .email("vet@petsalud.cl")
                .password("encoded")
                .nombre("Dra. Valentina")
                .rol(Rol.VETERINARIO)
                .build();
        usuarioDetails = new UsuarioDetails(veterinario);
    }

    @Test
    @DisplayName("generateToken con UsuarioDetails incluye subject, rol, usuarioId y fecha de expiracion valida")
    void generateToken_ConUsuarioDetails_Exitoso() {
        String token = jwtUtil.generateToken(usuarioDetails);

        assertThat(token).isNotBlank();
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("vet@petsalud.cl");
        assertThat(jwtUtil.extractRol(token)).isEqualTo("VETERINARIO");
        Integer usuarioId = jwtUtil.extractClaim(token, claims -> claims.get("usuarioId", Integer.class));
        assertThat(usuarioId).isEqualTo(7);
        assertThat(jwtUtil.extractExpiration(token)).isAfter(new Date());
        assertThat(jwtUtil.isTokenExpired(token)).isFalse();
        assertThat(jwtUtil.validateToken(token, usuarioDetails)).isTrue();
        assertThat(jwtUtil.getExpirationMs()).isEqualTo(3600000L);
    }

    @Test
    @DisplayName("generateToken con UserDetails estandar usa la primera autoridad o deja rol nulo si no hay autoridades")
    void generateToken_ConUserDetailsEstandar() {
        UserDetails userConRol = new User("admin@petsalud.cl", "pwd",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        UserDetails userSinRoles = new User("sinrol@petsalud.cl", "pwd", Collections.emptyList());

        String tokenConRol = jwtUtil.generateToken(userConRol);
        String tokenSinRol = jwtUtil.generateToken(userSinRoles);

        assertThat(jwtUtil.extractUsername(tokenConRol)).isEqualTo("admin@petsalud.cl");
        assertThat(jwtUtil.extractRol(tokenConRol)).isEqualTo("ROLE_ADMIN");
        assertThat(jwtUtil.validateToken(tokenConRol, userConRol)).isTrue();

        assertThat(jwtUtil.extractUsername(tokenSinRol)).isEqualTo("sinrol@petsalud.cl");
        assertThat(jwtUtil.extractRol(tokenSinRol)).isNull();
        assertThat(jwtUtil.validateToken(tokenSinRol, userSinRoles)).isTrue();
    }

    @Test
    @DisplayName("getSigningKey soporta clave UTF-8 no Base64 y clave Base64 corta recurriendo a bytes UTF-8")
    void generateToken_ConClaveUtf8YBase64Corta() {
        // Clave con caracteres no-Base64 (!, -, _) de al menos 32 bytes
        JwtUtil jwtUtf8 = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtf8, "secret", "clave_utf8_segura_petsalud_2026_!@#$%^&*");
        ReflectionTestUtils.setField(jwtUtf8, "expirationMs", 60000L);

        String tokenUtf8 = jwtUtf8.generateToken(usuarioDetails);
        assertThat(jwtUtf8.validateToken(tokenUtf8, usuarioDetails)).isTrue();

        // Clave Base64 valida cuya decodificacion tiene < 32 bytes (29 bytes), pero el string UTF-8 tiene 40 bytes (>= 32)
        JwtUtil jwtBase64Corta = new JwtUtil();
        ReflectionTestUtils.setField(jwtBase64Corta, "secret", "QUJDREVGR0hJSktMTU5PUFFSU1RVVldYWVowMTI=");
        ReflectionTestUtils.setField(jwtBase64Corta, "expirationMs", 60000L);

        String tokenCorto = jwtBase64Corta.generateToken(usuarioDetails);
        assertThat(jwtBase64Corta.validateToken(tokenCorto, usuarioDetails)).isTrue();
    }

    @Test
    @DisplayName("validateToken retorna false cuando el usuario no coincide, el token expiro o fue adulterado")
    void validateToken_CasosInvalidos() {
        String tokenValido = jwtUtil.generateToken(usuarioDetails);

        // Usuario distinto
        UserDetails otroUsuario = new User("otro@petsalud.cl", "pwd", Collections.emptyList());
        assertThat(jwtUtil.validateToken(tokenValido, otroUsuario)).isFalse();

        // Token adulterado / firma invalida
        assertThat(jwtUtil.validateToken(tokenValido + "adulterado", usuarioDetails)).isFalse();
        assertThat(jwtUtil.validateToken("no.es.un.jwt", usuarioDetails)).isFalse();

        // Token nulo o vacio (IllegalArgumentException capturada)
        assertThat(jwtUtil.validateToken(null, usuarioDetails)).isFalse();
        assertThat(jwtUtil.validateToken("", usuarioDetails)).isFalse();

        // Token firmado con otra clave secreta
        JwtUtil otroSecret = new JwtUtil();
        ReflectionTestUtils.setField(otroSecret, "secret", "otra_clave_secreta_totalmente_distinta_32_bytes_!");
        ReflectionTestUtils.setField(otroSecret, "expirationMs", 60000L);
        String tokenOtraFirma = otroSecret.generateToken(usuarioDetails);
        assertThat(jwtUtil.validateToken(tokenOtraFirma, usuarioDetails)).isFalse();

        // Token expirado
        JwtUtil jwtExpirado = new JwtUtil();
        ReflectionTestUtils.setField(jwtExpirado, "secret", BASE64_SECRET_256);
        ReflectionTestUtils.setField(jwtExpirado, "expirationMs", -5000L);
        String tokenExpirado = jwtExpirado.generateToken(usuarioDetails);

        assertThat(jwtExpirado.validateToken(tokenExpirado, usuarioDetails)).isFalse();
        assertThatThrownBy(() -> jwtExpirado.isTokenExpired(tokenExpirado))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
