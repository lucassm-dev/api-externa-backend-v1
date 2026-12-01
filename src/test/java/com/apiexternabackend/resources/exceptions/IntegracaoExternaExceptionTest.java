package com.apiexternabackend.resources.exceptions;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class IntegracaoExternaExceptionTest {

    @Test
    @DisplayName("Com causa e limite excedido mapeia para 429 e guarda a causa")
    void comCausaELimiteExcedidoMapeiaPara429() {
        RuntimeException causa = new RuntimeException("HTTP 429");

        IntegracaoExternaException e = new IntegracaoExternaException("EXT-009", "limite", true, causa);

        assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(e.isLimiteExcedido()).isTrue();
        assertThat(e.getCause()).isSameAs(causa);
    }

    @Test
    @DisplayName("Com causa e sem limite excedido mapeia para 503")
    void comCausaSemLimiteMapeiaPara503() {
        IntegracaoExternaException e = new IntegracaoExternaException("EXT-007", "fora", false, new RuntimeException());

        assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(e.isLimiteExcedido()).isFalse();
    }
}
