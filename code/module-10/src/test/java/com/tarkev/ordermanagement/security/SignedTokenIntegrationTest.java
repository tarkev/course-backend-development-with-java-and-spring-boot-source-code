package com.tarkev.ordermanagement.security;

import com.tarkev.ordermanagement.ApiIntegrationTest;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SignedTokenIntegrationTest extends ApiIntegrationTest {

    static final String ISSUER = "https://identity.tarkev.com";
    static final KeyPair KEYS = rsaKeyPair();
    static final String PRODUCT = """
            {"name": "Mechanical Keyboard", "priceCents": 8990}
            """;

    @TestConfiguration(proxyBeanMethods = false)
    static class TestIdentityProvider {

        @Bean
        JwtDecoder jwtDecoder() {
            NimbusJwtDecoder decoder = NimbusJwtDecoder
                    .withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
            decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(
                    new JwtIssuerValidator(ISSUER),
                    new JwtAudienceValidator("order-management-api")));
            return decoder;
        }
    }

    @Test
    void rolesClaimInSignedTokenGrantsAdmin() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .header("Authorization",
                                bearer("order-management-api", List.of("ADMIN")))
                        .contentType(APPLICATION_JSON).content(PRODUCT))
                .andExpect(status().isCreated());
    }

    @Test
    void tokenForAnotherAudienceIsRejected() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .header("Authorization",
                                bearer("billing-api", List.of("ADMIN")))
                        .contentType(APPLICATION_JSON).content(PRODUCT))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate",
                        containsString("invalid_token")))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    private static String bearer(String audience, List<String> roles) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject("admin-7")
                .audience(List.of(audience))
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(5)))
                .claim("roles", roles)
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        JwtEncoder identityProvider = NimbusJwtEncoder.withKeyPair(
                (RSAPublicKey) KEYS.getPublic(),
                (RSAPrivateKey) KEYS.getPrivate()).build();
        return "Bearer " + identityProvider
                .encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static KeyPair rsaKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
