package com.apiexternabackend.config;

import com.apiexternabackend.repositories.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SecurityConfigTest {

    @Test
    @DisplayName("Token de usuário que não existe mais no banco é rejeitado como conta excluída")
    void usuarioInexistenteEhContaExcluida() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findById(99L)).thenReturn(Optional.empty());
        SecurityConfig config = new SecurityConfig(null, null, repository, null);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("99").build();

        // autenticacaoDe é privado e só roda dentro da cadeia JWT; a reflexão evita subir o contexto inteiro
        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(config, "autenticacaoDe", jwt))
                .isInstanceOf(InvalidBearerTokenException.class);
    }
}
