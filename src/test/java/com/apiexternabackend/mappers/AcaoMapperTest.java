package com.apiexternabackend.mappers;

import com.apiexternabackend.domains.Acao;
import com.apiexternabackend.domains.dtos.AcaoResponseDTO;
import com.apiexternabackend.domains.enums.Mercado;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AcaoMapperTest {

    private final AcaoMapper mapper = new AcaoMapperImpl();

    @Test
    @DisplayName("toResponse retorna null para ação null")
    void toResponseNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    @DisplayName("toResponse mapeia os dados da ação")
    void toResponseCompleta() {
        Acao acao = new Acao();
        acao.setId(4L);
        acao.setTicker("AAPL");
        acao.setNomeEmpresa("Apple");
        acao.setMercado(Mercado.US);
        acao.setMoeda("USD");
        acao.setCotacaoAtual(new BigDecimal("190.10"));

        AcaoResponseDTO dto = mapper.toResponse(acao);

        assertThat(dto.getId()).isEqualTo(4L);
        assertThat(dto.getTicker()).isEqualTo("AAPL");
        assertThat(dto.getNomeEmpresa()).isEqualTo("Apple");
        assertThat(dto.getMercado()).isEqualTo(Mercado.US);
        assertThat(dto.getMoeda()).isEqualTo("USD");
        assertThat(dto.getCotacaoAtual()).isEqualByComparingTo("190.10");
    }
}
