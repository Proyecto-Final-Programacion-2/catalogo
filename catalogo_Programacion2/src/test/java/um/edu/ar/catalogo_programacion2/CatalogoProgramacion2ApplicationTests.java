package um.edu.ar.catalogo_programacion2;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
// Verifica que Catalogo confie solo en JWT compatibles con la configuracion de Turnos.
class CatalogoProgramacion2ApplicationTests {

    private static final String TEST_SECRET = "test-only-jwt-secret-at-least-32-bytes-long";

    @Autowired
    private MockMvc mockMvc;

    @Test
    // Sin credencial el filtro de seguridad corta la solicitud antes de resolver una ruta.
    void protectedApiRejectsAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/protected"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    // El token valido pasa seguridad; la ruta de prueba inexistente luego devuelve 404.
    void acceptsValidTokenIssuedByTurnosAndRejectsExpiredToken() throws Exception {
        String validToken = createToken(Instant.now().plusSeconds(60), List.of("ROLE_USER"));
        mockMvc.perform(get("/api/protected")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken))
            .andExpect(status().isNotFound());

        String expiredToken = createToken(Instant.now().minusSeconds(60), List.of("ROLE_USER"));
        mockMvc.perform(get("/api/protected")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
            .andExpect(status().isUnauthorized());
    }

    @Test
    // Un token firmado pero sin permiso no alcanza para acceder a la API.
    void rejectsTokenWithoutUserAuthority() throws Exception {
        String token = createToken(Instant.now().plusSeconds(60), List.of());

        mockMvc.perform(get("/api/protected")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isForbidden());
    }

    @Test
    void searchesProfessionalsFromLocalCatalogAndValidatesPagination() throws Exception {
        String validToken = createToken(Instant.now().plusSeconds(60), List.of("ROLE_USER"));

        mockMvc.perform(get("/api/professionals")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                .param("page", "0")
                .param("size", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/professionals")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                .param("size", "101"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void exposesSynchronizationStatusOnlyToAuthenticatedUsers() throws Exception {
        mockMvc.perform(get("/api/catalog/synchronization"))
            .andExpect(status().isUnauthorized());

        String validToken = createToken(Instant.now().plusSeconds(60), List.of("ROLE_USER"));
        mockMvc.perform(get("/api/catalog/synchronization")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.state").exists())
            .andExpect(jsonPath("$.currentCatalogVersion").value(0));
    }

    private String createToken(Instant expiresAt, List<String> authorities) {
        // Esta clave solo existe en el perfil de pruebas y no se usa en ejecucion real.
        SecretKey key = new SecretKeySpec(TEST_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant issuedAt = expiresAt.isBefore(Instant.now())
            ? expiresAt.minusSeconds(60)
            : Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("turnos-api")
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .subject("test-user")
            .claim("user_id", "1")
            .claim("authorities", authorities)
            .build();
        return encoder.encode(
            JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims
            )
        ).getTokenValue();
    }
}
