package com.apiexternabackend.infra.facade;

import com.apiexternabackend.infra.client.cnpj.CnpjClient;
import com.apiexternabackend.infra.client.cnpj.dto.CnpjResponseDTO;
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

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CnpjFacadeTest {

    private static final String CNPJ_VALIDO = "02332886000104";
    private static final String CNPJ_FORMATADO = "02.332.886/0001-04";
    private static final String CNPJ_DIGITOS_INVALIDOS = "12345678000100";

    @Mock
    private CnpjClient client;

    @InjectMocks
    private CnpjFacade facade;

    @Test
    @DisplayName("@spec:AC-415 CNPJ formatado é normalizado para 14 dígitos")
    void deveNormalizarCnpjFormatado() {
        String resultado = facade.normalizar(CNPJ_FORMATADO);

        assertThat(resultado).isEqualTo(CNPJ_VALIDO);
        assertThat(resultado).hasSize(14);
        assertThat(resultado).matches("\\d{14}");
    }

    @Test
    @DisplayName("@spec:AC-416 CNPJ com dígitos verificadores válidos passa a validação")
    void deveAceitarCnpjValido() {
        assertThatNoException().isThrownBy(() -> facade.validar(CNPJ_VALIDO));
    }

    @Test
    @DisplayName("@spec:AC-417 CNPJ com dígitos verificadores inválidos é rejeitado")
    void deveRejeitarCnpjComDigitosInvalidos() {
        assertThatThrownBy(() -> facade.validar(CNPJ_DIGITOS_INVALIDOS))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("dígitos verificadores inválidos");
    }

    @Test
    @DisplayName("@spec:AC-418 CNPJ com comprimento diferente de 14 é rejeitado")
    void deveRejeitarCnpjComComprimentoErrado() {
        assertThatThrownBy(() -> facade.validar("1234"))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("inválido");
    }

    @Test
    @DisplayName("@spec:AC-418 CNPJ nulo é rejeitado como formato inválido")
    void deveRejeitarCnpjNulo() {
        assertThatThrownBy(() -> facade.validar(null))
                .isInstanceOf(RegraVioladaException.class);
    }

    @Test
    @DisplayName("@spec:AC-433 CNPJ inválido traz o código COR-003 do catálogo")
    void deveTrazerCodigoCor003AoRejeitarCnpjInvalido() {
        assertThatThrownBy(() -> facade.validar(CNPJ_DIGITOS_INVALIDOS))
                .isInstanceOf(RegraVioladaException.class)
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("COR-003");
    }

    @Test
    @DisplayName("CNPJ nulo é normalizado para texto vazio")
    void deveNormalizarNuloParaVazio() {
        assertThat(facade.normalizar(null)).isEmpty();
    }

    @Test
    @DisplayName("CNPJ com 14 caracteres mas não numérico é rejeitado como formato inválido")
    void deveRejeitarCnpjComLetra() {
        assertThatThrownBy(() -> facade.validar("0233288600010A"))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("CNPJ inválido");
    }

    @Test
    @DisplayName("CNPJ com todos os dígitos iguais é rejeitado mesmo com dígitos verificadores que conferem")
    void deveRejeitarCnpjComDigitosRepetidos() {
        assertThatThrownBy(() -> facade.validar("00000000000000"))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("dígitos verificadores inválidos");
    }

    @Test
    @DisplayName("CNPJ com primeiro dígito verificador certo e segundo errado é rejeitado")
    void deveRejeitarCnpjComSegundoDigitoErrado() {
        assertThatThrownBy(() -> facade.validar("02332886000105"))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("dígitos verificadores inválidos");
    }

    @Test
    @DisplayName("Busca devolve os dados da Receita")
    void deveBuscarCnpj() {
        CnpjResponseDTO dto = new CnpjResponseDTO();
        when(client.buscarPorCnpj(CNPJ_VALIDO)).thenReturn(dto);

        assertThat(facade.buscar(CNPJ_VALIDO)).isSameAs(dto);
    }

    @Test
    @DisplayName("CNPJ inexistente na Receita (404) vira COR-003")
    void deveMapear404ParaCor003() {
        when(client.buscarPorCnpj(CNPJ_VALIDO)).thenThrow(feignException(404));

        assertThatThrownBy(() -> facade.buscar(CNPJ_VALIDO))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("não encontrado")
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("COR-003");
    }

    @Test
    @DisplayName("Outra falha HTTP da Receita vira EXT-007")
    void deveMapearOutraFalhaParaExt007() {
        when(client.buscarPorCnpj(CNPJ_VALIDO)).thenThrow(feignException(400));

        assertThatThrownBy(() -> facade.buscar(CNPJ_VALIDO))
                .isInstanceOf(IntegracaoExternaException.class)
                .extracting(e -> ((IntegracaoExternaException) e).getCodigo())
                .isEqualTo("EXT-007");
    }

    private FeignException feignException(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/cnpj/" + CNPJ_VALIDO,
                Collections.emptyMap(), null, new RequestTemplate());
        return FeignException.errorStatus("CnpjClient#buscarPorCnpj",
                Response.builder().status(status).request(request).build());
    }
}
