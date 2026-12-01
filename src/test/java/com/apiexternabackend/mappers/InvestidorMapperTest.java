package com.apiexternabackend.mappers;

import com.apiexternabackend.domains.Investidor;
import com.apiexternabackend.domains.Usuario;
import com.apiexternabackend.domains.dtos.InvestidorResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InvestidorMapperTest {

    private final InvestidorMapper mapper = new InvestidorMapperImpl();

    @Test
    @DisplayName("toResponse retorna null para investidor null")
    void toResponseNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    @DisplayName("toResponse mapeia investidor com o e-mail do usuário")
    void toResponseCompleto() {
        Usuario usuario = new Usuario();
        usuario.setEmail("ana@exemplo.com");
        Investidor investidor = new Investidor();
        investidor.setId(9L);
        investidor.setNome("Ana");
        investidor.setUsuario(usuario);

        InvestidorResponseDTO dto = mapper.toResponse(investidor);

        assertThat(dto.getId()).isEqualTo(9L);
        assertThat(dto.getNome()).isEqualTo("Ana");
        assertThat(dto.getEmail()).isEqualTo("ana@exemplo.com");
    }

    @Test
    @DisplayName("toResponse deixa o e-mail null quando o investidor não tem usuário")
    void toResponseSemUsuario() {
        Investidor investidor = new Investidor();
        investidor.setNome("Ana");

        InvestidorResponseDTO dto = mapper.toResponse(investidor);

        assertThat(dto.getEmail()).isNull();
        assertThat(dto.getNome()).isEqualTo("Ana");
    }
}
