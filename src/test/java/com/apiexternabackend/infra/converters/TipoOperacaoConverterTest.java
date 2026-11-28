package com.apiexternabackend.infra.converters;

import com.apiexternabackend.domains.enums.TipoOperacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TipoOperacaoConverterTest {

    private final TipoOperacaoConverter converter = new TipoOperacaoConverter();

    @Test
    @DisplayName("Tipo de operação é gravado pelo nome e lido de volta")
    void deveConverterIdaEVolta() {
        assertThat(converter.convertToDatabaseColumn(TipoOperacao.VENDA)).isEqualTo("VENDA");
        assertThat(converter.convertToEntityAttribute("COMPRA")).isEqualTo(TipoOperacao.COMPRA);
    }

    @Test
    @DisplayName("Nulo continua nulo nos dois sentidos")
    void deveManterNulo() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}
