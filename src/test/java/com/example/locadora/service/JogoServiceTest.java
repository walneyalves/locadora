package com.example.locadora.service;

import com.example.locadora.dto.JogoRequest;
import com.example.locadora.dto.JogoResponse;
import com.example.locadora.entity.Jogo;
import com.example.locadora.exception.BusinessException;
import com.example.locadora.exception.NotFoundException;
import com.example.locadora.repository.JogoRepository;
import com.example.locadora.util.InputSanitizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JogoServiceTest {

    @Mock
    private JogoRepository jogoRepository;

    @Mock
    private InputSanitizer inputSanitizer;

    private JogoService jogoService;

    @BeforeEach
    void setUp() {
        jogoService = new JogoService(
                jogoRepository,
                inputSanitizer
        );
    }

    @Test
    void deveCriarJogoComPrecoValido() {

        JogoRequest request = new JogoRequest(
                "God of War",
                "Ação",
                new BigDecimal("20.00"),
                "Jogo de ação"
        );

        when(inputSanitizer.sanitize("God of War"))
                .thenReturn("God of War");

        when(inputSanitizer.sanitize("Ação"))
                .thenReturn("Ação");

        when(inputSanitizer.sanitize("Jogo de ação"))
                .thenReturn("Jogo de ação");

        when(jogoRepository.save(any(Jogo.class)))
                .thenAnswer(invocation -> {
                    Jogo jogo = invocation.getArgument(0);
                    jogo.setId(1L);
                    return jogo;
                });

        JogoResponse response = jogoService.criar(request);

        assertEquals(1L, response.id());
        assertEquals("God of War", response.titulo());
        assertEquals("Ação", response.genero());
        assertEquals(new BigDecimal("20.00"), response.precoDiaria());
        assertTrue(response.disponivel());
        assertEquals("Jogo de ação", response.descricao());

        verify(jogoRepository).save(any(Jogo.class));
    }

    @Test
    void deveImpedirJogoComPrecoNulo() {

        JogoRequest request = new JogoRequest(
                "God of War",
                "Ação",
                null,
                "Jogo de ação"
        );

        assertThrows(
                BusinessException.class,
                () -> jogoService.criar(request)
        );

        verify(jogoRepository, never()).save(any(Jogo.class));
    }

    @Test
    void deveImpedirJogoComPrecoZero() {

        JogoRequest request = new JogoRequest(
                "God of War",
                "Ação",
                BigDecimal.ZERO,
                "Jogo de ação"
        );

        assertThrows(
                BusinessException.class,
                () -> jogoService.criar(request)
        );

        verify(jogoRepository, never()).save(any(Jogo.class));
    }

    @Test
    void deveImpedirJogoComPrecoNegativo() {

        JogoRequest request = new JogoRequest(
                "God of War",
                "Ação",
                new BigDecimal("-10.00"),
                "Jogo de ação"
        );

        assertThrows(
                BusinessException.class,
                () -> jogoService.criar(request)
        );

        verify(jogoRepository, never()).save(any(Jogo.class));
    }

    @Test
    void deveSanitizarDadosDoJogo() {

        JogoRequest request = new JogoRequest(
                "<b>God of War</b>",
                "<script>Ação</script>",
                new BigDecimal("20.00"),
                "<script>alert('x')</script>"
        );

        when(inputSanitizer.sanitize(request.titulo()))
                .thenReturn("God of War");

        when(inputSanitizer.sanitize(request.genero()))
                .thenReturn("Ação");

        when(inputSanitizer.sanitize(request.descricao()))
                .thenReturn("");

        when(jogoRepository.save(any(Jogo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        JogoResponse response = jogoService.criar(request);

        assertEquals("God of War", response.titulo());
        assertEquals("Ação", response.genero());
        assertEquals("", response.descricao());

        verify(inputSanitizer).sanitize(request.titulo());
        verify(inputSanitizer).sanitize(request.genero());
        verify(inputSanitizer).sanitize(request.descricao());
    }

    @Test
    void deveBuscarJogoExistente() {

        Jogo jogo = new Jogo();
        jogo.setId(10L);
        jogo.setTitulo("FIFA");
        jogo.setGenero("Esporte");
        jogo.setPrecoDiaria(new BigDecimal("15.00"));

        when(jogoRepository.findById(10L))
                .thenReturn(Optional.of(jogo));

        Jogo resultado = jogoService.buscarOuErro(10L);

        assertNotNull(resultado);
        assertEquals(10L, resultado.getId());
        assertEquals("FIFA", resultado.getTitulo());

        verify(jogoRepository).findById(10L);
    }

    @Test
    void deveLancarExcecaoQuandoJogoNaoExistir() {

        when(jogoRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> jogoService.buscarOuErro(999L)
        );

        verify(jogoRepository).findById(999L);
    }

    @Test
    void deveListarJogos() {

        Jogo jogo1 = new Jogo();
        jogo1.setId(1L);
        jogo1.setTitulo("God of War");
        jogo1.setGenero("Ação");
        jogo1.setPrecoDiaria(new BigDecimal("20.00"));
        jogo1.setDescricao("Ação");
        jogo1.setDisponivel(true);

        Jogo jogo2 = new Jogo();
        jogo2.setId(2L);
        jogo2.setTitulo("FIFA");
        jogo2.setGenero("Esporte");
        jogo2.setPrecoDiaria(new BigDecimal("15.00"));
        jogo2.setDescricao("Futebol");
        jogo2.setDisponivel(false);

        when(jogoRepository.findAll())
                .thenReturn(List.of(jogo1, jogo2));

        List<JogoResponse> resultado =
                jogoService.listar();

        assertEquals(2, resultado.size());

        assertEquals("God of War",
                resultado.get(0).titulo());

        assertEquals("FIFA",
                resultado.get(1).titulo());

        assertTrue(resultado.get(0).disponivel());
        assertFalse(resultado.get(1).disponivel());

        verify(jogoRepository).findAll();
    }

    @Test
    void deveAtualizarJogoExistente() {

        Jogo jogo = new Jogo();
        jogo.setId(5L);
        jogo.setTitulo("FIFA 23");
        jogo.setGenero("Esporte");
        jogo.setPrecoDiaria(new BigDecimal("15.00"));
        jogo.setDescricao("Antigo");

        JogoRequest request = new JogoRequest(
                "FIFA 24",
                "Esporte",
                new BigDecimal("18.00"),
                "Atualizado"
        );

        when(jogoRepository.findById(5L))
                .thenReturn(Optional.of(jogo));

        when(inputSanitizer.sanitize("FIFA 24"))
                .thenReturn("FIFA 24");

        when(inputSanitizer.sanitize("Esporte"))
                .thenReturn("Esporte");

        when(inputSanitizer.sanitize("Atualizado"))
                .thenReturn("Atualizado");

        when(jogoRepository.save(any(Jogo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        JogoResponse response =
                jogoService.atualizar(5L, request);

        assertEquals(5L, response.id());
        assertEquals("FIFA 24", response.titulo());
        assertEquals(new BigDecimal("18.00"),
                response.precoDiaria());
        assertEquals("Atualizado", response.descricao());

        verify(jogoRepository).save(any(Jogo.class));
    }
}