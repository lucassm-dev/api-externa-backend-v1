package com.apiexternabackend.services;

import com.apiexternabackend.domains.FotoPerfil;
import com.apiexternabackend.repositories.FotoPerfilRepository;
import com.apiexternabackend.resources.exceptions.RegraVioladaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FotoPerfilServiceTest {

    @Mock private FotoPerfilRepository repository;

    @InjectMocks
    private FotoPerfilService service;

    private static byte[] ascii(String texto) {
        return texto.getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    @DisplayName("Conteúdo RIFF....WEBP é reconhecido como WebP")
    void deveReconhecerWebp() {
        assertThat(FotoPerfilService.tipo(ascii("RIFF\0\0\0\0WEBPVP8 "))).isEqualTo("image/webp");
    }

    @Test
    @DisplayName("Conteúdo RIFF que não é WEBP (ex.: WAVE) não é aceito como imagem")
    void deveRecusarRiffQueNaoEWebp() {
        assertThat(FotoPerfilService.tipo(ascii("RIFF\0\0\0\0WAVEfmt "))).isNull();
    }

    @Test
    @DisplayName("Conteúdo menor que qualquer assinatura não é aceito como imagem")
    void deveRecusarConteudoCurtoDemais() {
        assertThat(FotoPerfilService.tipo(new byte[]{(byte) 0xFF, (byte) 0xD8})).isNull();
    }

    @Test
    @DisplayName("Envio de foto grava o conteúdo com o tipo detectado pela assinatura, não pelo Content-Type")
    void deveGravarFotoComTipoDaAssinatura() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2};

        service.enviar(7L, new MockMultipartFile("arquivo", "foto.jpg", "image/jpeg", png));

        ArgumentCaptor<FotoPerfil> captor = ArgumentCaptor.forClass(FotoPerfil.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(7L);
        assertThat(captor.getValue().getTipo()).isEqualTo("image/png");
        assertThat(captor.getValue().getConteudo()).isEqualTo(png);
    }

    @Test
    @DisplayName("Foto acima de 10 MB é recusada com AUT-016")
    void deveRecusarFotoGrande() {
        byte[] grande = new byte[(int) FotoPerfilService.TAMANHO_MAXIMO + 1];

        assertThatThrownBy(() -> service.enviar(7L, new MockMultipartFile("arquivo", grande)))
                .isInstanceOf(RegraVioladaException.class)
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("AUT-016");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Arquivo que não é JPEG, PNG nem WebP é recusado com AUT-017")
    void deveRecusarFormatoDesconhecido() {
        assertThatThrownBy(() -> service.enviar(7L, new MockMultipartFile("arquivo", ascii("GIF89a....."))))
                .isInstanceOf(RegraVioladaException.class)
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("AUT-017");
        verify(repository, never()).save(any());
    }
}
