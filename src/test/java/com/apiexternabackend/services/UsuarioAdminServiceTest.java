package com.apiexternabackend.services;

import com.apiexternabackend.domains.dtos.UsuarioAdminResponseDTO;
import com.apiexternabackend.domains.enums.Papel;
import com.apiexternabackend.domains.enums.SituacaoUsuario;
import com.apiexternabackend.repositories.CarteiraAcaoRepository;
import com.apiexternabackend.repositories.CarteiraRepository;
import com.apiexternabackend.repositories.InvestidorRepository;
import com.apiexternabackend.repositories.RegistroAdministrativoRepository;
import com.apiexternabackend.repositories.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class UsuarioAdminServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private InvestidorRepository investidorRepository;
    @Mock private CarteiraRepository carteiraRepository;
    @Mock private CarteiraAcaoRepository carteiraAcaoRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RegistroAdministrativoRepository registroRepository;

    @InjectMocks
    private UsuarioAdminService service;

    @Test
    @DisplayName("Listar usuários excluídos devolve página vazia sem consultar o banco")
    void deveDevolverPaginaVaziaParaExcluidos() {
        PageRequest pagina = PageRequest.of(0, 20);

        Page<UsuarioAdminResponseDTO> resposta = service.listar(SituacaoUsuario.EXCLUIDO, Papel.INVESTIDOR, pagina);

        assertThat(resposta.getContent()).isEmpty();
        assertThat(resposta.getPageable()).isEqualTo(pagina);
        verifyNoInteractions(usuarioRepository);
    }
}
