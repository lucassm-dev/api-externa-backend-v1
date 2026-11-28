package com.apiexternabackend.mappers;

import com.apiexternabackend.domains.Corretora;
import com.apiexternabackend.domains.dtos.CorretoraResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CorretoraMapperTest {

    private final CorretoraMapper mapper = new CorretoraMapperImpl();

    @Test
    @DisplayName("toResponse retorna null para corretora null")
    void toResponseNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    @DisplayName("toResponse mapeia os dados da corretora")
    void toResponseCompleta() {
        Corretora corretora = new Corretora();
        corretora.setId(5L);
        corretora.setCnpj("02332886000104");
        corretora.setRazaoSocial("XP Investimentos");
        corretora.setUf("SP");
        corretora.setValidadaNaCvm(true);
        corretora.setDescontinuada(false);

        CorretoraResponseDTO dto = mapper.toResponse(corretora);

        assertThat(dto.getId()).isEqualTo(5L);
        assertThat(dto.getCnpj()).isEqualTo("02332886000104");
        assertThat(dto.getRazaoSocial()).isEqualTo("XP Investimentos");
        assertThat(dto.getUf()).isEqualTo("SP");
        assertThat(dto.getValidadaNaCvm()).isTrue();
        assertThat(dto.getDescontinuada()).isFalse();
    }
}
