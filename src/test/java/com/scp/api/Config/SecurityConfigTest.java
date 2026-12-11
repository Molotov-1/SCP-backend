package com.scp.api.Config;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityConfigTest {

    private static final String CLAVE = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    private static final String OTRA_CLAVE = Base64.getEncoder()
            .encodeToString("fedcba9876543210fedcba9876543210".getBytes(StandardCharsets.UTF_8));

    @Test
    void unTokenFirmadoSePuedeDecodificarConLosMismosDatos() {
        SecurityConfig config = crearConfig(CLAVE);
        Instant ahora = Instant.now();

        String token = codificar(config.jwtEncoder(), ahora, ahora.plus(1, ChronoUnit.HOURS));
        Jwt jwt = config.jwtDecoder().decode(token);

        assertEquals("ana@scp.cl", jwt.getSubject());
        assertEquals("admin", jwt.getClaimAsString("rol"));
    }

    @Test
    void unTokenExpiradoSeRechaza() {
        SecurityConfig config = crearConfig(CLAVE);
        Instant ahora = Instant.now();

        String token = codificar(
                config.jwtEncoder(),
                ahora.minus(3, ChronoUnit.HOURS),
                ahora.minus(2, ChronoUnit.HOURS));
        JwtDecoder decoder = config.jwtDecoder();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void unTokenFirmadoConOtraClaveSeRechaza() {
        Instant ahora = Instant.now();

        String token = codificar(
                crearConfig(OTRA_CLAVE).jwtEncoder(),
                ahora,
                ahora.plus(1, ChronoUnit.HOURS));
        JwtDecoder decoder = crearConfig(CLAVE).jwtDecoder();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void elRolDelTokenSeConvierteEnUnaAutoridadEnMayusculas() {
        SecurityConfig config = crearConfig(CLAVE);
        Jwt jwt = jwtConRol("admin");

        AbstractAuthenticationToken autenticacion = config.jwtAuthenticationConverter().convert(jwt);

        assertTrue(autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void elRolUsuarioTambienSeConvierte() {
        SecurityConfig config = crearConfig(CLAVE);

        AbstractAuthenticationToken autenticacion =
                config.jwtAuthenticationConverter().convert(jwtConRol("usuario"));

        assertEquals(1, autenticacion.getAuthorities().size());
        assertTrue(autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_USUARIO")));
    }

    private SecurityConfig crearConfig(String clave) {
        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "jwtSecret", clave);
        ReflectionTestUtils.setField(config, "allowedOrigins", "http://localhost:5173");
        return config;
    }

    private String codificar(JwtEncoder encoder, Instant emitido, Instant expira) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("scp-api")
                .issuedAt(emitido)
                .expiresAt(expira)
                .subject("ana@scp.cl")
                .claim("rol", "admin")
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)
        ).getTokenValue();
    }

    private Jwt jwtConRol(String rol) {
        return Jwt.withTokenValue("token-de-prueba")
                .header("alg", "HS256")
                .subject("ana@scp.cl")
                .claim("rol", rol)
                .build();
    }
}