package com.apiexternabackend.services;

import com.apiexternabackend.domains.Usuario;
import com.apiexternabackend.domains.enums.Papel;
import com.apiexternabackend.domains.enums.SituacaoUsuario;
import com.apiexternabackend.repositories.CodigoRecuperacaoRepository;
import com.apiexternabackend.repositories.UsuarioRepository;
import com.apiexternabackend.resources.exceptions.CredenciaisInvalidasException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrocaEmailServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CodigoRecuperacaoRepository codigoRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JavaMailSender mailSender;

    @InjectMocks
    private TrocaEmailService service;

    @Test
    @DisplayName("Pedido de troca de e-mail de conta excluída responde AUT-005 sem enviar código")
    void deveRecusarPedidoDeContaExcluida() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(
                new Usuario(1L, "joao@email.com", "hash", Papel.INVESTIDOR, SituacaoUsuario.EXCLUIDO)));

        assertThatThrownBy(() -> service.pedir(1L, "novo@email.com", "senha123"))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .extracting(e -> ((CredenciaisInvalidasException) e).getCodigo())
                .isEqualTo("AUT-005");

        verifyNoInteractions(passwordEncoder, mailSender, codigoRepository);
    }
}
