package com.apiexternabackend.mappers;

import com.apiexternabackend.domains.Carteira;
import com.apiexternabackend.domains.Corretora;
import com.apiexternabackend.domains.Investidor;
import com.apiexternabackend.domains.dtos.CarteiraResponseDTO;
import com.apiexternabackend.domains.enums.Mercado;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CarteiraMapperTest {

    private final CarteiraMapper mapper = new CarteiraMapperImpl();

    @Test
    @DisplayName("toResponse retorna null para carteira null")
    void toResponseNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    @DisplayName("toResponse mapeia carteira BR completa, com dados do investidor e da corretora")
    void toResponseCompleta() {
        Investidor investidor = new Investidor();
        investidor.setId(3L);
        Corretora corretora = new Corretora();
        corretora.setId(5L);
        corretora.setRazaoSocial("XP Investimentos");
        corretora.setDescontinuada(true);
        Carteira carteira = new Carteira();
        carteira.setId(1L);
        carteira.setInvestidor(investidor);
        carteira.setCorretora(corretora);
        carteira.setMercado(Mercado.BR);
        carteira.setNome("Longo prazo");
        carteira.setAtiva(false);

        CarteiraResponseDTO dto = mapper.toResponse(carteira);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getInvestidorId()).isEqualTo(3L);
        assertThat(dto.getCorretoraId()).isEqualTo(5L);
        assertThat(dto.getNomeCorretora()).isEqualTo("XP Investimentos");
        assertThat(dto.getCorretoraDescontinuada()).isTrue();
        assertThat(dto.getMercado()).isEqualTo(Mercado.BR);
        assertThat(dto.getMoeda()).isEqualTo("BRL");
        assertThat(dto.getNome()).isEqualTo("Longo prazo");
        assertThat(dto.getAtiva()).isFalse();
    }

    @Test
    @DisplayName("toResponse deixa campos de investidor e corretora null quando ausentes, e mercado US vira USD")
    void toResponseAninhadosNull() {
        Carteira carteira = new Carteira();
        carteira.setMercado(Mercado.US);

        CarteiraResponseDTO dto = mapper.toResponse(carteira);

        assertThat(dto.getInvestidorId()).isNull();
        assertThat(dto.getCorretoraId()).isNull();
        assertThat(dto.getNomeCorretora()).isNull();
        assertThat(dto.getCorretoraDescontinuada()).isNull();
        assertThat(dto.getMoeda()).isEqualTo("USD");
    }
}
