package com.apiexternabackend.services;

import com.apiexternabackend.config.JwtService;
import org.springframework.security.oauth2.jwt.Jwt;
import com.apiexternabackend.domains.Investidor;
import com.apiexternabackend.domains.Usuario;
import com.apiexternabackend.domains.enums.Papel;
import com.apiexternabackend.domains.enums.SituacaoUsuario;
import com.apiexternabackend.domains.dtos.AuthCadastroRequestDTO;
import com.apiexternabackend.domains.dtos.AuthLoginRequestDTO;
import com.apiexternabackend.domains.dtos.AuthTokenResponseDTO;
import com.apiexternabackend.domains.dtos.InvestidorResponseDTO;
import com.apiexternabackend.mappers.InvestidorMapper;
import com.apiexternabackend.repositories.FotoPerfilRepository;
import com.apiexternabackend.repositories.InvestidorRepository;
import com.apiexternabackend.repositories.UsuarioRepository;
import com.apiexternabackend.resources.exceptions.AcessoNegadoException;
import com.apiexternabackend.resources.exceptions.CredenciaisInvalidasException;
import com.apiexternabackend.resources.exceptions.RecursoDuplicadoException;
import com.apiexternabackend.resources.exceptions.RegraVioladaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutenticacaoServiceTest {

    @Mock private InvestidorRepository repository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private InvestidorMapper mapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private FotoPerfilRepository fotoPerfilRepository;

    @InjectMocks
    private AutenticacaoService service;

    private Usuario usuario;
    private Investidor investidor;

    @BeforeEach
    void setUp() {
        usuario = new Usuario(1L, "joao@email.com", "hash-bcrypt", Papel.INVESTIDOR, SituacaoUsuario.ATIVO);
        investidor = new Investidor(1L, usuario, "João Silva", "12345678901", LocalDateTime.now(), true);
    }

    @Test
    @DisplayName("@spec:AC-001 Cadastro com credenciais válidas cria a conta")
    void deveCadastrarComCredenciaisValidas() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("João Silva", "joao@email.com", "12345678901", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(false);
        when(repository.existsByCpfAndAtivoTrue(dto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any())).thenReturn(usuario);
        when(repository.save(any())).thenReturn(investidor);
        when(mapper.toResponse(investidor)).thenReturn(new InvestidorResponseDTO(1L, "João Silva", "joao@email.com"));

        InvestidorResponseDTO result = service.cadastrar(dto);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEmail()).isEqualTo("joao@email.com");
    }

    @Test
    @DisplayName("@spec:AC-002 Identificador de login (e-mail) é único")
    void deveRejeitarLoginDuplicado() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("João", "joao@email.com", "12345678901", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(dto))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessageContaining("E-mail");
    }

    @Test
    @DisplayName("@spec:AC-003 Senha nunca é guardada em texto puro — é o hash do encoder que é persistido")
    void deveSalvarSenhaComoHash() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("João", "joao@email.com", "12345678901", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(false);
        when(repository.existsByCpfAndAtivoTrue(dto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("$2a$10$hashFicticio");
        when(usuarioRepository.save(any())).thenReturn(usuario);
        when(repository.save(any())).thenReturn(investidor);
        when(mapper.toResponse(investidor)).thenReturn(new InvestidorResponseDTO(1L, "João", "joao@email.com"));

        service.cadastrar(dto);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getSenha()).isEqualTo("$2a$10$hashFicticio");
        assertThat(captor.getValue().getSenha()).isNotEqualTo("senha123");
    }

    @Test
    @DisplayName("@spec:AC-435 CPF duplicado é recusado")
    void deveRejeitarCpfDuplicado() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("João", "joao@email.com", "12345678901", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(false);
        when(repository.existsByCpfAndAtivoTrue(dto.getCpf())).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(dto))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessageContaining("CPF");
    }

    @Test
    @DisplayName("@spec:AC-436 Senha fora da política mínima (8+, letra e número) é recusada")
    void deveRejeitarSenhaForaDaPolitica() {
        when(usuarioRepository.existsByEmailAndSituacaoNot(anyString(), eq(SituacaoUsuario.EXCLUIDO))).thenReturn(false);
        when(repository.existsByCpfAndAtivoTrue(anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.cadastrar(new AuthCadastroRequestDTO("João", "joao@email.com", "12345678901", "curta1")))
                .isInstanceOf(RegraVioladaException.class);
        assertThatThrownBy(() -> service.cadastrar(new AuthCadastroRequestDTO("João", "joao@email.com", "12345678901", "somenteletras")))
                .isInstanceOf(RegraVioladaException.class);
        assertThatThrownBy(() -> service.cadastrar(new AuthCadastroRequestDTO("João", "joao@email.com", "12345678901", "12345678")))
                .isInstanceOf(RegraVioladaException.class);
    }

    @Test
    @DisplayName("@spec:AC-004 Login com credenciais corretas autentica")
    void deveAutenticarComCredenciaisCorretas() {
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha123", "hash-bcrypt")).thenReturn(true);
        Instant expiracao = Instant.now().plusSeconds(3600);
        when(jwtService.gerar(1L, Papel.INVESTIDOR)).thenReturn(jwt("token-jwt-ficticio", expiracao));

        AuthTokenResponseDTO result = service.login(new AuthLoginRequestDTO("joao@email.com", "senha123"));

        assertThat(result.getToken()).isEqualTo("token-jwt-ficticio");
        assertThat(result.getTipo()).isEqualTo("Bearer");
        assertThat(result.getExpiraEm()).isEqualTo(expiracao);
    }

    @Test
    @DisplayName("@spec:AC-005 Login com senha incorreta é recusado com mensagem genérica")
    void deveRecusarSenhaIncorreta() {
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha-errada", "hash-bcrypt")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new AuthLoginRequestDTO("joao@email.com", "senha-errada")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    @Test
    @DisplayName("@spec:AC-005 Login com e-mail inexistente é recusado com a MESMA mensagem genérica")
    void deveRecusarEmailInexistenteComMensagemIdentica() {
        when(usuarioRepository.findByEmailAndSituacaoNot("naoexiste@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new AuthLoginRequestDTO("naoexiste@email.com", "qualquer123")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    @Test
    @DisplayName("@spec:AC-503 Login de investidor excluído é recusado com a mesma mensagem genérica")
    void deveRecusarLoginDeInvestidorExcluido() {
        // investidor inativo não aparece em findByEmailAndAtivoTrue — mesmo caminho de "não existe"
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new AuthLoginRequestDTO("joao@email.com", "senha123")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    @Test
    @DisplayName("@spec:AC-505 E-mail de investidor excluído pode ser reaproveitado no cadastro")
    void devePermitirCadastroComEmailDeInvestidorExcluido() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("Outro Nome", "joao@email.com", "99988877766", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(false); // só o excluído tinha esse e-mail
        when(repository.existsByCpfAndAtivoTrue(dto.getCpf())).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any())).thenReturn(usuario);
        when(repository.save(any())).thenReturn(investidor);
        when(mapper.toResponse(investidor)).thenReturn(new InvestidorResponseDTO(2L, "Outro Nome", "joao@email.com"));

        InvestidorResponseDTO result = service.cadastrar(dto);

        assertThat(result.getEmail()).isEqualTo("joao@email.com");
        verify(repository).save(any());
    }

    @Test
    @DisplayName("@spec:AC-506 CPF de investidor excluído pode ser reaproveitado no cadastro")
    void devePermitirCadastroComCpfDeInvestidorExcluido() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("Outro Nome", "novo@email.com", "12345678901", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(false);
        when(repository.existsByCpfAndAtivoTrue(dto.getCpf())).thenReturn(false); // só o excluído tinha esse CPF
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any())).thenReturn(usuario);
        when(repository.save(any())).thenReturn(investidor);
        when(mapper.toResponse(investidor)).thenReturn(new InvestidorResponseDTO(2L, "Outro Nome", "novo@email.com"));

        assertThat(service.cadastrar(dto)).isNotNull();
        verify(repository).save(any());
    }

    @Test
    @DisplayName("@spec:AC-507 Duplicidade entre investidores ATIVOS continua bloqueada")
    void deveBloquearDuplicidadeEntreAtivos() {
        AuthCadastroRequestDTO dto = new AuthCadastroRequestDTO("Outro", "joao@email.com", "99988877766", "senha123");
        when(usuarioRepository.existsByEmailAndSituacaoNot(dto.getEmail(), SituacaoUsuario.EXCLUIDO)).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(dto))
                .isInstanceOf(RecursoDuplicadoException.class)
                .extracting(e -> ((RecursoDuplicadoException) e).getCodigo())
                .isEqualTo("AUT-001");
    }

    @Test
    @DisplayName("@spec:AC-508 Login com e-mail reaproveitado autentica o investidor ATIVO")
    void deveAutenticarInvestidorAtivoComEmailReaproveitado() {
        // o e-mail existe em duas linhas (uma inativa, uma ativa) — a consulta filtrada
        // devolve só a ativa, sem quebrar por resultado múltiplo
        Usuario ativo = new Usuario(2L, "joao@email.com", "hash-novo", Papel.INVESTIDOR, SituacaoUsuario.ATIVO);
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.of(ativo));
        when(passwordEncoder.matches("senha123", "hash-novo")).thenReturn(true);
        when(jwtService.gerar(2L, Papel.INVESTIDOR)).thenReturn(jwt("token-do-ativo", Instant.now().plusSeconds(3600)));

        AuthTokenResponseDTO result = service.login(new AuthLoginRequestDTO("joao@email.com", "senha123"));

        assertThat(result.getToken()).isEqualTo("token-do-ativo");
        verify(jwtService).gerar(2L, Papel.INVESTIDOR);
    }

    @Test
    @DisplayName("@spec:AC-552 Bloqueado com a senha certa recebe 403 AUT-009; com a senha errada, a mensagem genérica")
    void deveAvisarBloqueioSoComSenhaCerta() {
        usuario.setSituacao(SituacaoUsuario.BLOQUEADO);
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha123", "hash-bcrypt")).thenReturn(true);
        when(passwordEncoder.matches("senha-errada", "hash-bcrypt")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new AuthLoginRequestDTO("joao@email.com", "senha123")))
                .isInstanceOf(AcessoNegadoException.class)
                .hasMessage("Conta bloqueada. Procure o suporte.")
                .extracting(e -> ((AcessoNegadoException) e).getCodigo())
                .isEqualTo("AUT-009");
        assertThatThrownBy(() -> service.login(new AuthLoginRequestDTO("joao@email.com", "senha-errada")))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    @Test
    @DisplayName("@spec:AC-558 ADMIN faz login e o token é gerado com o papel ADMIN")
    void deveAutenticarAdminComPapelAdmin() {
        usuario.setPapel(Papel.ADMIN);
        when(usuarioRepository.findByEmailAndSituacaoNot("joao@email.com", SituacaoUsuario.EXCLUIDO)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha123", "hash-bcrypt")).thenReturn(true);
        when(jwtService.gerar(1L, Papel.ADMIN)).thenReturn(jwt("token-admin", Instant.now().plusSeconds(3600)));

        assertThat(service.login(new AuthLoginRequestDTO("joao@email.com", "senha123")).getToken()).isEqualTo("token-admin");
        verify(jwtService).gerar(1L, Papel.ADMIN);
    }

    private static Jwt jwt(String valor, Instant expiracao) {
        return Jwt.withTokenValue(valor).header("alg", "HS256").subject("1")
                .issuedAt(expiracao.minusSeconds(3600)).expiresAt(expiracao).build();
    }

    @Test
    @DisplayName("Usuário logado traz nome do investidor e URL da foto quando há foto")
    void deveMontarUsuarioLogadoComNomeEFoto() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.findById(1L)).thenReturn(Optional.of(investidor));
        when(fotoPerfilRepository.existsById(1L)).thenReturn(true);

        com.apiexternabackend.domains.dtos.UsuarioLogadoResponseDTO resposta = service.usuarioLogado(1L);

        assertThat(resposta.nome()).isEqualTo("João Silva");
        assertThat(resposta.email()).isEqualTo("joao@email.com");
        assertThat(resposta.fotoUrl()).isEqualTo("/auth/me/foto");
    }

    @Test
    @DisplayName("Usuário logado com conta excluída responde AUT-005 como token inválido")
    void deveRecusarUsuarioLogadoComContaExcluida() {
        usuario.setSituacao(SituacaoUsuario.EXCLUIDO);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.usuarioLogado(1L))
                .isInstanceOf(CredenciaisInvalidasException.class)
                .extracting(e -> ((CredenciaisInvalidasException) e).getCodigo())
                .isEqualTo("AUT-005");
    }
}
