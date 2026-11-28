package com.apiexternabackend.services;

import com.apiexternabackend.domains.dtos.RelatorioUsoResponseDTO;
import com.apiexternabackend.repositories.RegistroUsoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelatorioUsoServiceTest {

    @Mock private RegistroUsoRepository repository;

    @InjectMocks
    private RelatorioUsoService service;

    @Test
    @DisplayName("Picos por hora aceitam a hora vinda do driver como Timestamp ou como LocalDateTime")
    void deveConverterHoraDoPicoNosDoisFormatosDoDriver() {
        LocalDate dia = LocalDate.of(2026, 11, 20);
        LocalDateTime inicio = dia.atStartOfDay();
        LocalDateTime fim = dia.plusDays(1).atStartOfDay();
        LocalDateTime dezHoras = dia.atTime(10, 0);
        LocalDateTime onzeHoras = dia.atTime(11, 0);
        when(repository.picosPorHora(inicio, fim)).thenReturn(List.of(
                new Object[]{Timestamp.valueOf(dezHoras), 5L},
                new Object[]{onzeHoras, 3}));
        when(repository.usuariosQueMaisChamaram(inicio, fim)).thenReturn(List.of());
        when(repository.contarNoPeriodo(inicio, fim)).thenReturn(8L);

        RelatorioUsoResponseDTO resposta = service.relatorio(dia, dia);

        assertThat(resposta.total()).isEqualTo(8L);
        assertThat(resposta.picos()).containsExactly(
                new RelatorioUsoResponseDTO.Pico(dezHoras, 5L),
                new RelatorioUsoResponseDTO.Pico(onzeHoras, 3L));
    }
}
