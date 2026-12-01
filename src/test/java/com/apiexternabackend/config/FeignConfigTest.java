package com.apiexternabackend.config;

import com.apiexternabackend.resources.exceptions.IntegracaoExternaException;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class FeignConfigTest {

    private final ErrorDecoder decoder = new FeignConfig().errorDecoder();

    private Response resposta(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/externo",
                Collections.emptyMap(), null, new RequestTemplate());
        return Response.builder().status(status).request(request).build();
    }

    @Test
    @DisplayName("Erro 4xx continua FeignException para o adapter tratar com contexto")
    void erro4xxViraFeignException() {
        Exception erro = decoder.decode("Client#metodo", resposta(404));

        assertThat(erro).isInstanceOf(FeignException.NotFound.class);
    }

    @Test
    @DisplayName("Erro 5xx vira IntegracaoExternaException EXT-010 com 503")
    void erro5xxViraExt010() {
        Exception erro = decoder.decode("Client#metodo", resposta(502));

        assertThat(erro).isInstanceOfSatisfying(IntegracaoExternaException.class, e -> {
            assertThat(e.getCodigo()).isEqualTo("EXT-010");
            assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
            assertThat(e.getMessage()).contains("HTTP 502");
        });
    }
}
