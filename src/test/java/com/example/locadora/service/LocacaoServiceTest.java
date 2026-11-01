package com.example.locadora.service;

import com.example.locadora.config.AppSecurityProperties;
import com.example.locadora.config.SecurityMode;
import com.example.locadora.dto.DevolucaoRequest;
import com.example.locadora.dto.LocacaoRequest;
import com.example.locadora.dto.LocacaoResponse;
import com.example.locadora.entity.Cliente;
import com.example.locadora.entity.Jogo;
import com.example.locadora.entity.Locacao;
import com.example.locadora.exception.BusinessException;
import com.example.locadora.exception.NotFoundException;
import com.example.locadora.repository.LocacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LocacaoServiceTest {

    @Mock
    private LocacaoRepository locacaoRepository;

    @Mock
    private ClienteService clienteService;

    @Mock
    private JogoService jogoService;

    private AppSecurityProperties securityProperties;

    private LocacaoService locacaoService;

    @BeforeEach
    void setUp() {
        securityProperties = new AppSecurityProperties();
        securityProperties.setMode(SecurityMode.SECURE);

        locacaoService = new LocacaoService(
                locacaoRepository,
                clienteService,
                jogoService,
                securityProperties
        );
    }

    @Test
    void deveRegistrarLocacaoComJogoDisponivel() {

        Cliente cliente = new Cliente();
        cliente.setId(1L);

        Jogo jogo = criarJogo(true);

        when(clienteService.buscar(1L)).thenReturn(cliente);
        when(jogoService.buscarOuErro(10L)).thenReturn(jogo);

        when(locacaoRepository.save(any(Locacao.class)))
                .thenAnswer(invocation -> {
                    Locacao locacao = invocation.getArgument(0);
                    locacao.setId(100L);
                    return locacao;
                });

        LocacaoRequest request =
                new LocacaoRequest(1L, 10L, 3);

        LocacaoResponse response =
                locacaoService.registrar(request);

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals(1L, response.clienteId());
        assertEquals(10L, response.jogoId());
        assertEquals(new BigDecimal("60.00"), response.valorTotal());

        assertFalse(jogo.isDisponivel());

        verify(clienteService).buscar(1L);
        verify(jogoService).buscarOuErro(10L);
        verify(locacaoRepository).save(any(Locacao.class));
    }

    @Test
    void deveImpedirLocacaoDeJogoIndisponivelNoModoSeguro() {

        Cliente cliente = new Cliente();
        cliente.setId(1L);

        Jogo jogo = criarJogo(false);

        when(clienteService.buscar(1L)).thenReturn(cliente);
        when(jogoService.buscarOuErro(10L)).thenReturn(jogo);

        LocacaoRequest request =
                new LocacaoRequest(1L, 10L, 3);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> locacaoService.registrar(request)
        );

        assertEquals("Jogo indisponível", exception.getMessage());

        verify(locacaoRepository, never()).save(any(Locacao.class));
    }

    @Test
    void deveRegistrarDevolucaoDentroDoPrazo() {

        Jogo jogo = criarJogo(true);

        Cliente cliente = new Cliente();
        cliente.setId(1L);

        Locacao locacao = new Locacao();
        locacao.setId(100L);
        locacao.setCliente(cliente);
        locacao.setJogo(jogo);
        locacao.setDataLocacao(LocalDate.now().minusDays(3));
        locacao.setDataDevolucaoPrevista(LocalDate.now());
        locacao.setValorTotal(new BigDecimal("60.00"));

        when(locacaoRepository.findById(100L))
                .thenReturn(Optional.of(locacao));

        when(locacaoRepository.save(any(Locacao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DevolucaoRequest request =
                new DevolucaoRequest(LocalDate.now());

        LocacaoResponse response =
                locacaoService.registrarDevolucao(100L, request);

        assertNotNull(response);
        assertEquals("FECHADA", response.status());
        assertEquals(LocalDate.now(), response.dataDevolucaoReal());
        assertEquals(new BigDecimal("60.00"), response.valorTotal());
        assertTrue(jogo.isDisponivel());

        verify(locacaoRepository).save(locacao);
    }

    @Test
    void deveCalcularMultaQuandoDevolucaoEstiverAtrasada() {

        Jogo jogo = criarJogo(true);

        Cliente cliente = new Cliente();
        cliente.setId(1L);

        Locacao locacao = new Locacao();
        locacao.setId(100L);
        locacao.setCliente(cliente);
        locacao.setJogo(jogo);
        locacao.setDataLocacao(LocalDate.now().minusDays(5));
        locacao.setDataDevolucaoPrevista(LocalDate.now().minusDays(2));
        locacao.setValorTotal(new BigDecimal("60.00"));

        when(locacaoRepository.findById(100L))
                .thenReturn(Optional.of(locacao));

        when(locacaoRepository.save(any(Locacao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DevolucaoRequest request =
                new DevolucaoRequest(LocalDate.now());

        LocacaoResponse response =
                locacaoService.registrarDevolucao(100L, request);

        /*
         * 2 dias de atraso
         * diária = R$ 20,00
         * multa = 20 x 2 x 0,5 = R$ 20,00
         * total = R$ 80,00
         */
        assertEquals(
        0,
        new BigDecimal("80.00").compareTo(response.valorTotal())
);
        assertEquals("FECHADA", response.status());
        assertTrue(jogo.isDisponivel());

        verify(locacaoRepository).save(locacao);
    }

    @Test
    void deveLancarExcecaoQuandoLocacaoNaoExistir() {

        when(locacaoRepository.findById(999L))
                .thenReturn(Optional.empty());

        DevolucaoRequest request =
                new DevolucaoRequest(LocalDate.now());

        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> locacaoService.registrarDevolucao(999L, request)
        );

        assertEquals(
                "Locação não encontrada",
                exception.getMessage()
        );

        verify(locacaoRepository, never()).save(any(Locacao.class));
    }

    private Jogo criarJogo(boolean disponivel) {

        Jogo jogo = new Jogo();

        jogo.setId(10L);
        jogo.setTitulo("God of War");
        jogo.setGenero("Ação");
        jogo.setPrecoDiaria(new BigDecimal("20.00"));
        jogo.setDisponivel(disponivel);

        return jogo;
    }
}