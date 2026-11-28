package com.apiexternabackend.mappers;

import com.apiexternabackend.domains.Acao;
import com.apiexternabackend.domains.CarteiraAcao;
import com.apiexternabackend.domains.dtos.CarteiraAcaoResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CarteiraAcaoMapperTest {

    private final CarteiraAcaoMapper mapper = new CarteiraAcaoMapperImpl();

    @Test
    @DisplayName("toResponse retorna null para posição null")
    void toResponseNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    @DisplayName("toResponse mapeia posição completa com os dados da ação")
    void toResponseCompleta() {
        LocalDateTime dataHora = LocalDateTime.of(2026, 1, 2, 10, 0);
        Acao acao = new Acao();
        acao.setTicker("VALE3");
        acao.setNomeEmpresa("Vale");
        acao.setCotacaoAtual(new BigDecimal("60.00"));
        acao.setDataHoraCotacao(dataHora);
        CarteiraAcao carteiraAcao = new CarteiraAcao();
        carteiraAcao.setId(2L);
        carteiraAcao.setAcao(acao);
        carteiraAcao.setQuantidade(10);
        carteiraAcao.setPrecoMedio(new BigDecimal("55.00"));

        CarteiraAcaoResponseDTO dto = mapper.toResponse(carteiraAcao);

        assertThat(dto.getId()).isEqualTo(2L);
        assertThat(dto.getTicker()).isEqualTo("VALE3");
        assertThat(dto.getNomeEmpresa()).isEqualTo("Vale");
        assertThat(dto.getCotacaoAtual()).isEqualByComparingTo("60.00");
        assertThat(dto.getDataHoraCotacao()).isEqualTo(dataHora);
        assertThat(dto.getQuantidade()).isEqualTo(10);
        assertThat(dto.getPrecoMedio()).isEqualByComparingTo("55.00");
        assertThat(dto.getRentabilidadeNaoRealizada()).isNull();
    }

    @Test
    @DisplayName("toResponse deixa os campos da ação null quando a posição não tem ação")
    void toResponseSemAcao() {
        CarteiraAcao carteiraAcao = new CarteiraAcao();
        carteiraAcao.setQuantidade(4);

        CarteiraAcaoResponseDTO dto = mapper.toResponse(carteiraAcao);

        assertThat(dto.getTicker()).isNull();
        assertThat(dto.getNomeEmpresa()).isNull();
        assertThat(dto.getCotacaoAtual()).isNull();
        assertThat(dto.getDataHoraCotacao()).isNull();
        assertThat(dto.getQuantidade()).isEqualTo(4);
    }
}
