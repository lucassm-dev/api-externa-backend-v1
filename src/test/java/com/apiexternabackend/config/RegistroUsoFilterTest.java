package com.apiexternabackend.config;

import com.apiexternabackend.domains.RegistroUso;
import com.apiexternabackend.services.RegistroUsoService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RegistroUsoFilterTest {

    @Mock
    private RegistroUsoService registroUsoService;

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/carteiras/7");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    private RegistroUsoFilter filtro() {
        return new RegistroUsoFilter(registroUsoService);
    }

    private void autenticar(Object principal) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private RegistroUso registroGravado() {
        ArgumentCaptor<RegistroUso> captor = ArgumentCaptor.forClass(RegistroUso.class);
        verify(registroUsoService).registrar(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("Requisição sem autenticação segue a cadeia e não é registrada")
    void semAutenticacaoNaoRegistra() throws Exception {
        FilterChain chain = mock(FilterChain.class);

        filtro().doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(registroUsoService);
    }

    @Test
    @DisplayName("Autenticação cujo principal não é InvestidorPrincipal não é registrada")
    void principalDeOutroTipoNaoRegistra() throws Exception {
        autenticar("anonimo");
        FilterChain chain = mock(FilterChain.class);

        filtro().doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(registroUsoService);
    }

    @Test
    @DisplayName("Rota de controller grava o padrão da rota e o status da resposta")
    void rotaDeControllerGravaPadrao() throws Exception {
        autenticar(new InvestidorPrincipal(42L));
        request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, mock(HandlerMethod.class));
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/carteiras/{id}");

        filtro().doFilter(request, response, (req, res) -> response.setStatus(201));

        RegistroUso registro = registroGravado();
        assertThat(registro.getUsuarioId()).isEqualTo(42L);
        assertThat(registro.getMetodo()).isEqualTo("GET");
        assertThat(registro.getRota()).isEqualTo("/carteiras/{id}");
        assertThat(registro.getStatus()).isEqualTo(201);
    }

    @Test
    @DisplayName("Rota fora de controller grava 'desconhecida', nunca a URL digitada")
    void rotaForaDeControllerGravaDesconhecida() throws Exception {
        autenticar(new InvestidorPrincipal(42L));

        filtro().doFilter(request, response, (req, res) -> response.setStatus(404));

        RegistroUso registro = registroGravado();
        assertThat(registro.getRota()).isEqualTo("desconhecida");
        assertThat(registro.getStatus()).isEqualTo(404);
    }

    @Test
    @DisplayName("AccessDeniedException lançada direto é registrada como 403 e propagada")
    void accessDeniedDiretoRegistra403() {
        autenticar(new InvestidorPrincipal(42L));
        AccessDeniedException negado = new AccessDeniedException("negado");

        assertThatThrownBy(() -> filtro().doFilter(request, response, (req, res) -> { throw negado; }))
                .isSameAs(negado);
        assertThat(registroGravado().getStatus()).isEqualTo(403);
    }

    @Test
    @DisplayName("AccessDeniedException embrulhada em ServletException é registrada como 403 e propagada")
    void accessDeniedEmbrulhadoRegistra403() {
        autenticar(new InvestidorPrincipal(42L));
        ServletException embrulhada = new ServletException("falha", new AccessDeniedException("negado"));

        assertThatThrownBy(() -> filtro().doFilter(request, response, (req, res) -> { throw embrulhada; }))
                .isSameAs(embrulhada);
        assertThat(registroGravado().getStatus()).isEqualTo(403);
    }

    @Test
    @DisplayName("Outra exceção é propagada sem registro")
    void outraExcecaoNaoRegistra() {
        autenticar(new InvestidorPrincipal(42L));
        IllegalStateException erro = new IllegalStateException("quebrou");

        assertThatThrownBy(() -> filtro().doFilter(request, response, (req, res) -> { throw erro; }))
                .isSameAs(erro);
        verifyNoInteractions(registroUsoService);
    }
}
