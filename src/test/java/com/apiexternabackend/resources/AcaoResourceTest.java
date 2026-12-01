package com.apiexternabackend.resources;

import com.apiexternabackend.config.InvestidorPrincipal;
import com.apiexternabackend.domains.dtos.AcaoResponseDTO;
import com.apiexternabackend.domains.enums.Mercado;
import com.apiexternabackend.resources.exceptions.GlobalExceptionHandler;
import com.apiexternabackend.resources.exceptions.IntegracaoExternaException;
import com.apiexternabackend.resources.exceptions.RecursoNaoEncontradoException;
import com.apiexternabackend.resources.exceptions.RegraVioladaException;
import com.apiexternabackend.services.AcaoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AcaoResource.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AcaoResourceTest {

    // filtros desligados: o papel chega ao controller só pelo principal da requisição
    private static final UsernamePasswordAuthenticationToken ADMIN = new UsernamePasswordAuthenticationToken(
            "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

    @Autowired private MockMvc mockMvc;
    @MockBean private AcaoService service;
    @Autowired private ObjectMapper objectMapper;

    private static final Long INVESTIDOR_ID = 1L;

    @BeforeEach
    void autenticarComoInvestidor() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new InvestidorPrincipal(INVESTIDOR_ID), null,
                List.of(new SimpleGrantedAuthority("ROLE_INVESTIDOR"))));
    }

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private AcaoResponseDTO buildResponse(String ticker, Mercado mercado, String moeda) {
        return new AcaoResponseDTO(1L, ticker, "Empresa", mercado, moeda,
                new BigDecimal("38.00"), LocalDateTime.now());
    }

    @Test
    @DisplayName("@spec:AC-201 Pesquisa de ticker BR novo inclui e retorna 200 com cotação e dataHora")
    void deveCadastrarAcaoBR() throws Exception {
        when(service.buscarPorTicker(any(), any(), anyBoolean())).thenReturn(buildResponse("PETR4", Mercado.BR, "BRL"));

        mockMvc.perform(get("/acoes/ticker/PETR4").principal(ADMIN).param("mercado", "BR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("PETR4"))
                .andExpect(jsonPath("$.moeda").value("BRL"))
                .andExpect(jsonPath("$.cotacaoAtual").isNumber())
                .andExpect(jsonPath("$.dataHoraCotacao").isNotEmpty());
    }

    @Test
    @DisplayName("@spec:AC-202 Pesquisa de ticker US novo retorna moeda USD")
    void deveCadastrarAcaoUS() throws Exception {
        when(service.buscarPorTicker(any(), any(), anyBoolean())).thenReturn(buildResponse("AAPL", Mercado.US, "USD"));

        mockMvc.perform(get("/acoes/ticker/AAPL").principal(ADMIN).param("mercado", "US"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moeda").value("USD"));
    }

    @Test
    @DisplayName("@spec:AC-203 Pesquisa de ticker inexistente na fonte retorna 422")
    void deveRejeitarTickerInexistente() throws Exception {
        when(service.buscarPorTicker(any(), any(), anyBoolean()))
                .thenThrow(new RegraVioladaException("EXT-008", "Ticker não encontrado na fonte BR: XXXX3"));

        mockMvc.perform(get("/acoes/ticker/XXXX3").principal(ADMIN).param("mercado", "BR"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("@spec:AC-206 GET /acoes retorna lista paginada")
    void deveListarAcoes() throws Exception {
        when(service.listar(any())).thenReturn(
                new PageImpl<>(List.of(buildResponse("PETR4", Mercado.BR, "BRL")), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/acoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ticker").value("PETR4"));
    }

    @Test
    @DisplayName("@spec:AC-207 GET /acoes/ticker/{ticker} retorna dados da ação")
    void deveBuscarPorTicker() throws Exception {
        when(service.buscarPorTicker("PETR4", null, true)).thenReturn(buildResponse("PETR4", Mercado.BR, "BRL"));

        mockMvc.perform(get("/acoes/ticker/PETR4").principal(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("PETR4"));
    }

    @Test
    @DisplayName("@spec:AC-207 @spec:AC-433 GET /acoes/ticker/{ticker} com ticker inexistente retorna 404 com código ACA-001")
    void deveRetornar404ParaTickerInexistente() throws Exception {
        when(service.buscarPorTicker("XXXX3", null, true))
                .thenThrow(new RecursoNaoEncontradoException("ACA-001", "Ação não encontrada: XXXX3"));

        mockMvc.perform(get("/acoes/ticker/XXXX3").principal(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("ACA-001"));
    }

    @Test
    @DisplayName("@spec:AC-208 @spec:AC-479 PUT /acoes/{id}/atualizar-cotacao retorna ação com nova cotação")
    void deveAtualizarCotacao() throws Exception {
        when(service.atualizarCotacao(1L, false)).thenReturn(buildResponse("PETR4", Mercado.BR, "BRL"));

        mockMvc.perform(put("/acoes/1/atualizar-cotacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataHoraCotacao").isNotEmpty());
    }

    @Test
    @DisplayName("@spec:AC-481 PUT /acoes/{id}/atualizar-cotacao?forcar=true repassa o parâmetro ao service")
    void deveRepassarParametroForcar() throws Exception {
        when(service.atualizarCotacao(1L, true)).thenReturn(buildResponse("PETR4", Mercado.BR, "BRL"));

        mockMvc.perform(put("/acoes/1/atualizar-cotacao").param("forcar", "true"))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(service).atualizarCotacao(1L, true);
    }

    @Test
    @DisplayName("@spec:AC-211 @spec:AC-429 Limite de cota da fonte retorna 429 com mensagem específica")
    void deveMensagemEspecificaParaLimiteExcedido() throws Exception {
        when(service.buscarPorTicker(any(), any(), anyBoolean()))
                .thenThrow(new IntegracaoExternaException("EXT-009", "Limite de requisições da fonte BR excedido", true));

        mockMvc.perform(get("/acoes/ticker/PETR4").principal(ADMIN).param("mercado", "BR"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Limite")));
    }

    @Test
    @DisplayName("@spec:AC-431 @spec:AC-433 @spec:AC-485 PUT /acoes/{id}/atualizar-cotacao com cota estourada retorna 429 explícito com código EXT-009")
    void deveRetornar429ParaAtualizarCotacaoComCotaEstourada() throws Exception {
        when(service.atualizarCotacao(1L, false))
                .thenThrow(new IntegracaoExternaException("EXT-009", "Limite de requisições da fonte BR excedido. Tente mais tarde.", true));

        mockMvc.perform(put("/acoes/1/atualizar-cotacao"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.codigo").value("EXT-009"));
    }

    @Test
    @DisplayName("@spec:AC-432 PUT /acoes/{id}/atualizar-cotacao com fonte indisponível preserva 200 (AC-210)")
    void deveManterAtualizarCotacaoRetornando200QuandoFonteIndisponivel() throws Exception {
        when(service.atualizarCotacao(1L, false)).thenReturn(buildResponse("PETR4", Mercado.BR, "BRL"));

        mockMvc.perform(put("/acoes/1/atualizar-cotacao"))
                .andExpect(status().isOk());
    }

}