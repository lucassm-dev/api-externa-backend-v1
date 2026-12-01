package com.apiexternabackend.mappers;

import com.apiexternabackend.domains.Acao;
import com.apiexternabackend.domains.Carteira;
import com.apiexternabackend.domains.Operacao;
import com.apiexternabackend.domains.dtos.OperacaoResponseDTO;
import com.apiexternabackend.domains.enums.TipoOperacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class OperacaoMapperTest {

    private final OperacaoMapper mapper = new OperacaoMapperImpl();

    private Operacao operacao(String preco, Boolean precoManual, String cotacao) {
        Operacao operacao = new Operacao();
        operacao.setQuantidade(3);
        operacao.setPrecoUnitario(new BigDecimal(preco));
        operacao.setPrecoManual(precoManual);
        operacao.setCotacaoNoMomento(cotacao == null ? null : new BigDecimal(cotacao));
        return operacao;
    }

    @Test
    @DisplayName("toResponse retorna null para operação null")
    void toResponseNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    @DisplayName("toResponse mapeia operação completa, com valor total e campos aninhados")
    void toResponseCompleta() {
        Carteira carteira = new Carteira();
        carteira.setId(7L);
        Acao acao = new Acao();
        acao.setTicker("PETR4");
        acao.setMoeda("BRL");
        LocalDateTime dataHora = LocalDateTime.of(2026, 1, 2, 10, 0);

        Operacao operacao = operacao("10.50", false, "10.00");
        operacao.setId(1L);
        operacao.setCarteira(carteira);
        operacao.setAcao(acao);
        operacao.setTipo(TipoOperacao.values()[0]);
        operacao.setDataHora(dataHora);
        operacao.setPrecoMedioCompraNoMomento(new BigDecimal("9.00"));
        operacao.setLucroRealizado(new BigDecimal("4.50"));
        operacao.setTaxaCambioNaOperacao(new BigDecimal("5.20"));

        OperacaoResponseDTO dto = mapper.toResponse(operacao);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getCarteiraId()).isEqualTo(7L);
        assertThat(dto.getTicker()).isEqualTo("PETR4");
        assertThat(dto.getMoeda()).isEqualTo("BRL");
        assertThat(dto.getTipo()).isEqualTo(TipoOperacao.values()[0]);
        assertThat(dto.getQuantidade()).isEqualTo(3);
        assertThat(dto.getPrecoUnitario()).isEqualByComparingTo("10.50");
        assertThat(dto.getValorTotal()).isEqualByComparingTo("31.50");
        assertThat(dto.getDataHora()).isEqualTo(dataHora);
        assertThat(dto.getPrecoMedioCompraNoMomento()).isEqualByComparingTo("9.00");
        assertThat(dto.getLucroRealizado()).isEqualByComparingTo("4.50");
        assertThat(dto.getTaxaCambioNaOperacao()).isEqualByComparingTo("5.20");
        assertThat(dto.getAvisos()).isEmpty();
    }

    @Test
    @DisplayName("toResponse deixa carteiraId, ticker e moeda null quando carteira e ação são null")
    void toResponseAninhadosNull() {
        OperacaoResponseDTO dto = mapper.toResponse(operacao("2", false, null));

        assertThat(dto.getCarteiraId()).isNull();
        assertThat(dto.getTicker()).isNull();
        assertThat(dto.getMoeda()).isNull();
        assertThat(dto.getValorTotal()).isEqualByComparingTo("6");
    }

    @Test
    @DisplayName("sem aviso quando o preço não foi informado manualmente, mesmo com desvio grande")
    void semAvisoPrecoAutomatico() {
        assertThat(mapper.calcularAvisos(operacao("1000", false, "10"))).isEmpty();
        assertThat(mapper.calcularAvisos(operacao("1000", null, "10"))).isEmpty();
    }

    @Test
    @DisplayName("sem aviso quando não há cotação no momento")
    void semAvisoSemCotacao() {
        assertThat(mapper.calcularAvisos(operacao("1000", true, null))).isEmpty();
    }

    @Test
    @DisplayName("sem aviso quando a cotação no momento é zero")
    void semAvisoCotacaoZero() {
        assertThat(mapper.calcularAvisos(operacao("1000", true, "0"))).isEmpty();
    }

    @Test
    @DisplayName("sem aviso quando o preço manual fica dentro da faixa entre 0,1x e 10x da cotação")
    void semAvisoDentroDaFaixa() {
        assertThat(mapper.calcularAvisos(operacao("99.99", true, "10"))).isEmpty();
        assertThat(mapper.calcularAvisos(operacao("1.01", true, "10"))).isEmpty();
    }

    @Test
    @DisplayName("avisa desvio acima quando o preço manual é 10x ou mais a cotação")
    void avisoAcima() {
        assertThat(mapper.calcularAvisos(operacao("100", true, "10"))).containsExactly(
                "O preço informado (100) está 10.0000x acima da cotação atual (10). Confirme se está correto.");
    }

    @Test
    @DisplayName("avisa desvio abaixo quando o preço manual é 0,1x ou menos a cotação")
    void avisoAbaixo() {
        assertThat(mapper.calcularAvisos(operacao("1", true, "10"))).containsExactly(
                "O preço informado (1) está 10x abaixo da cotação atual (10). Confirme se está correto.");
    }

    @Test
    @DisplayName("toResponse inclui o aviso de desvio calculado")
    void toResponseComAviso() {
        assertThat(mapper.toResponse(operacao("1", true, "20")).getAvisos())
                .containsExactly("O preço informado (1) está 20x abaixo da cotação atual (20). Confirme se está correto.");
    }
}
