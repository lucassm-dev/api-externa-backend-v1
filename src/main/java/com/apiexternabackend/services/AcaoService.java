package com.apiexternabackend.services;

import com.apiexternabackend.domains.Acao;
import com.apiexternabackend.domains.dtos.AcaoResponseDTO;
import com.apiexternabackend.domains.enums.Mercado;
import com.apiexternabackend.infra.adapter.BrapiAdapter;
import com.apiexternabackend.infra.adapter.CotacaoAdapter;
import com.apiexternabackend.infra.adapter.CotacaoResultado;
import com.apiexternabackend.infra.adapter.TwelveDataAdapter;
import com.apiexternabackend.mappers.AcaoMapper;
import com.apiexternabackend.repositories.AcaoRepository;
import com.apiexternabackend.resources.exceptions.IntegracaoExternaException;
import com.apiexternabackend.resources.exceptions.RecursoNaoEncontradoException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AcaoService {

    private final AcaoRepository repository;
    private final AcaoMapper mapper;
    private final BrapiAdapter brapiAdapter;
    private final TwelveDataAdapter twelveDataAdapter;
    private final CotacaoCacheService cotacaoCacheService;

    public Page<AcaoResponseDTO> listar(Pageable pageable) {
        return repository.findAllByAtivoTrue(pageable).map(mapper::toResponse);
    }

    // ADR-015 / spec-21: a pesquisa do ADMIN inclui no catálogo o ticker que a fonte do mercado conhece
    public AcaoResponseDTO buscarPorTicker(String ticker, Mercado mercado, boolean podeIncluir) {
        String normalizado = ticker.toUpperCase().trim();
        return repository.findByTickerAndAtivoTrue(normalizado)
                .map(mapper::toResponse)
                .orElseGet(() -> incluir(normalizado, mercado, podeIncluir));
    }

    private AcaoResponseDTO incluir(String ticker, Mercado mercado, boolean podeIncluir) {
        if (mercado == null) {
            throw new RecursoNaoEncontradoException("ACA-001", "Ação não encontrada: " + ticker);
        }
        if (!podeIncluir) {
            throw new AccessDeniedException("Só o ADMIN inclui ação no catálogo");
        }
        CotacaoResultado cotacao = adapterPara(mercado).buscarCotacao(ticker);

        Acao acao = new Acao();
        acao.setTicker(ticker);
        acao.setMercado(mercado);
        acao.setMoeda(mercado == Mercado.BR ? "BRL" : "USD");
        acao.setCotacaoAtual(cotacao.preco());
        acao.setDataHoraCotacao(cotacao.dataHora());
        return mapper.toResponse(repository.save(acao));
    }

    public AcaoResponseDTO atualizarCotacao(Long id, boolean forcar) {
        Acao acao = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("ACA-001", "Ação não encontrada: " + id));

        try {
            cotacaoCacheService.obter(acao, forcar); // AC-477/AC-478/AC-481: TTL, forçar e persistência
            return mapper.toResponse(acao);
        } catch (IntegracaoExternaException e) {
            if (e.isLimiteExcedido()) {
                // AC-431/AC-485: cota estourada não é silenciada — propaga 429 explícito
                throw e;
            }
            // RN-Q05/AC-210/AC-432: fonte indisponível (não é cota) → retorna última cotação conhecida
            log.warn("Fonte de cotação indisponível para {}: {}. Retornando última cotação conhecida.",
                    acao.getTicker(), e.getMessage());
            acao.setDataHoraCotacao(acao.getDataHoraCotacao() != null ? acao.getDataHoraCotacao() : LocalDateTime.now());
            return mapper.toResponse(acao);
        }
    }

    private CotacaoAdapter adapterPara(Mercado mercado) {
        return mercado == Mercado.BR ? brapiAdapter : twelveDataAdapter;
    }
}
