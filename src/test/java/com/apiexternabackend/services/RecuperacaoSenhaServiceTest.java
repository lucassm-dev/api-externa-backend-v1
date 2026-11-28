package com.apiexternabackend.services;

import com.apiexternabackend.domains.CodigoRecuperacao;
import com.apiexternabackend.domains.Usuario;
import com.apiexternabackend.domains.enums.Papel;
import com.apiexternabackend.domains.enums.SituacaoUsuario;
import com.apiexternabackend.repositories.CodigoRecuperacaoRepository;
import com.apiexternabackend.repositories.UsuarioRepository;
import com.apiexternabackend.resources.exceptions.RegraVioladaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecuperacaoSenhaServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CodigoRecuperacaoRepository codigoRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JavaMailSender mailSender;

    @InjectMocks
    private RecuperacaoSenhaService service;

    @Test
    @DisplayName("Código certo com nova senha fora da política é recusado com AUT-008 e não consome o código")
    void deveRecusarNovaSenhaForaDaPolitica() {
        Usuario usuario = new Usuario(1L, "joao@email.com", "hash-antigo", Papel.INVESTIDOR, SituacaoUsuario.ATIVO);
        CodigoRecuperacao codigo = new CodigoRecuperacao();
        codigo.setUsuario(usuario);
        codigo.setCodigoHash("hash-codigo");
        codigo.setExpiraEm(Instant.now().plusSeconds(300));
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO))
                .thenReturn(Optional.of(usuario));
        when(codigoRepository.findFirstByUsuarioAndNovoEmailIsNullAndUsadoEmIsNullOrderByCriadoEmDesc(usuario))
                .thenReturn(Optional.of(codigo));
        when(passwordEncoder.matches("123456", "hash-codigo")).thenReturn(true);

        assertThatThrownBy(() -> service.redefinir("joao@email.com", "123456", "semnumero"))
                .isInstanceOf(RegraVioladaException.class)
                .extracting(e -> ((RegraVioladaException) e).getCodigo())
                .isEqualTo("AUT-008");

        assertThat(codigo.getUsadoEm()).isNull();
        assertThat(codigo.getTentativas()).isZero();
        assertThat(usuario.getSenha()).isEqualTo("hash-antigo");
        verify(passwordEncoder, never()).encode(anyString());
    }
}
