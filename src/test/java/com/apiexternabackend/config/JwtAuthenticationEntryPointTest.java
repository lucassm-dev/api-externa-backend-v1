package com.apiexternabackend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationEntryPointTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final JwtAuthenticationEntryPoint entryPoint = new JwtAuthenticationEntryPoint(objectMapper);

    private String codigoPara(OAuth2Error erroDoValidador) throws Exception {
        var causa = new JwtValidationException("inválido", List.of(erroDoValidador));
        var resposta = new MockHttpServletResponse();

        entryPoint.commence(new MockHttpServletRequest("GET", "/carteiras"), resposta,
                new InvalidBearerTokenException("inválido", causa));

        assertThat(resposta.getStatus()).isEqualTo(401);
        return objectMapper.readTree(resposta.getContentAsString()).get("codigo").asText();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "The iss claim is not valid")
    @DisplayName("Erro do validador sem descrição ou sem 'expired' é token inválido AUT-005")
    void erroSemExpiredEhTokenInvalido(String descricao) throws Exception {
        assertThat(codigoPara(new OAuth2Error("invalid_token", descricao, null))).isEqualTo("AUT-005");
    }

    @Test
    @DisplayName("Erro do validador com 'expired' na descrição é token expirado AUT-006")
    void erroComExpiredEhTokenExpirado() throws Exception {
        assertThat(codigoPara(new OAuth2Error("invalid_token", "Jwt expired at 2026-01-01T00:00:00Z", null)))
                .isEqualTo("AUT-006");
    }
}
