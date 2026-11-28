package com.apiexternabackend.infra.facade;

import com.apiexternabackend.infra.client.cep.CepClient;
import com.apiexternabackend.infra.client.cep.dto.CepResponseDTO;
import com.apiexternabackend.resources.exceptions.IntegracaoExternaException;
import com.apiexternabackend.resources.exceptions.RegraVioladaException;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CepFacadeTest {

    @Mock
    private CepClient client;

    @InjectMocks
    private CepFacade facade;

    @Test
    @DisplayName("CEP formatado é limpo antes da consulta e o endereço encontrado é devolvido")
    void deveBuscarCepLimpo() {
        CepResponseDTO dto = new CepResponseDTO();
        dto.setLocalidade("São Paulo");
        when(client.buscarPorCep("01310100")).thenReturn(dto);

        CepResponseDTO resultado = facade.buscar("01310-100");

        assertThat(resultado.getLocalidade()).isEqualTo("São Paulo");
        verify(client).buscarPorCep("01310100");
    }

    @Test
    @DisplayName("Resposta nula do ViaCEP vira COR-003 CEP não encontrado")
    void deveRejeitarRespostaNula() {
        when(client.buscarPorCep("00000000")).thenReturn(null);

        assertThatThrownBy(() -> facade.buscar("00000-000"))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("CEP não encontrado")
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("COR-003");
    }

    @Test
    @DisplayName("ViaCEP com erro=true vira COR-003 CEP não encontrado")
    void deveRejeitarRespostaComErro() {
        CepResponseDTO dto = new CepResponseDTO();
        dto.setErro("true");
        when(client.buscarPorCep("99999999")).thenReturn(dto);

        assertThatThrownBy(() -> facade.buscar("99999999"))
                .isInstanceOf(RegraVioladaException.class)
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("COR-003");
    }

    @Test
    @DisplayName("Falha HTTP do ViaCEP vira EXT-007 com 503")
    void deveMapearFalhaFeignParaExt007() {
        Request request = Request.create(Request.HttpMethod.GET, "/01310100/json/",
                Collections.emptyMap(), null, new RequestTemplate());
        FeignException falha = FeignException.errorStatus("CepClient#buscarPorCep",
                Response.builder().status(400).request(request).build());
        when(client.buscarPorCep("01310100")).thenThrow(falha);

        assertThatThrownBy(() -> facade.buscar("01310100"))
                .isInstanceOf(IntegracaoExternaException.class)
                .hasCause(falha)
                .satisfies(ex -> {
                    IntegracaoExternaException e = (IntegracaoExternaException) ex;
                    assertThat(e.getCodigo()).isEqualTo("EXT-007");
                    assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });
    }
}
