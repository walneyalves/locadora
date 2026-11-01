package com.example.locadora.service;

import com.example.locadora.config.AppSecurityProperties;
import com.example.locadora.dto.ClienteRequest;
import com.example.locadora.dto.ClienteResponse;
import com.example.locadora.entity.Cliente;
import com.example.locadora.exception.BusinessException;
import com.example.locadora.exception.NotFoundException;
import com.example.locadora.repository.ClienteRepository;
import com.example.locadora.util.DataProtectionService;
import com.example.locadora.util.InputSanitizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private DataProtectionService dataProtectionService;

    @Mock
    private InputSanitizer inputSanitizer;

    private AppSecurityProperties securityProperties;
    private ClienteService clienteService;

    @BeforeEach
    void setUp() {
        securityProperties = new AppSecurityProperties();
        clienteService = new ClienteService(
                clienteRepository,
                dataProtectionService,
                inputSanitizer,
                securityProperties
        );
    }

    @Test
    void deveCriarClienteComDadosValidos() {

        ClienteRequest request = new ClienteRequest(
                "João da Silva",
                "joao@email.com",
                "12345678901",
                "27999999999"
        );

        when(clienteRepository.findAll()).thenReturn(List.of());

        when(inputSanitizer.sanitize("João da Silva"))
                .thenReturn("João da Silva");

        when(inputSanitizer.sanitize("joao@email.com"))
                .thenReturn("joao@email.com");

        when(inputSanitizer.sanitize("27999999999"))
                .thenReturn("27999999999");

        when(dataProtectionService.protect("12345678901"))
                .thenReturn("DOCUMENTO_CIFRADO");

        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocation -> {
                    Cliente cliente = invocation.getArgument(0);
                    cliente.setId(1L);
                    return cliente;
                });

        when(dataProtectionService.reveal("DOCUMENTO_CIFRADO"))
                .thenReturn("12345678901");

        ClienteResponse response = clienteService.criar(request);

        assertEquals(1L, response.id());
        assertEquals("João da Silva", response.nome());
        assertEquals("joao@email.com", response.email());
        assertEquals("12345678901", response.documento());
        assertEquals("27999999999", response.telefone());

        verify(dataProtectionService).protect("12345678901");
        verify(clienteRepository).save(any(Cliente.class));
    }

    @Test
    void deveImpedirClienteComEmailDuplicado() {

        Cliente existente = new Cliente();
        existente.setId(1L);
        existente.setNome("Cliente Existente");
        existente.setEmail("JOAO@EMAIL.COM");

        ClienteRequest request = new ClienteRequest(
                "João da Silva",
                "joao@email.com",
                "12345678901",
                "27999999999"
        );

        when(clienteRepository.findAll())
                .thenReturn(List.of(existente));

        assertThrows(
                BusinessException.class,
                () -> clienteService.criar(request)
        );

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    void deveSanitizarDadosNoModoSeguro() {

        ClienteRequest request = new ClienteRequest(
                "<b>João</b>",
                "<script>alert('x')</script>joao@email.com",
                "12345678901",
                "<b>27999999999</b>"
        );

        when(clienteRepository.findAll()).thenReturn(List.of());

        when(inputSanitizer.sanitize(request.nome()))
                .thenReturn("João");

        when(inputSanitizer.sanitize(request.email()))
                .thenReturn("joao@email.com");

        when(inputSanitizer.sanitize(request.telefone()))
                .thenReturn("27999999999");

        when(dataProtectionService.protect(request.documento()))
                .thenReturn("DOCUMENTO_CIFRADO");

        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(dataProtectionService.reveal("DOCUMENTO_CIFRADO"))
                .thenReturn(request.documento());

        ClienteResponse response = clienteService.criar(request);

        assertEquals("João", response.nome());
        assertEquals("joao@email.com", response.email());
        assertEquals("27999999999", response.telefone());

        verify(inputSanitizer).sanitize(request.nome());
        verify(inputSanitizer).sanitize(request.email());
        verify(inputSanitizer).sanitize(request.telefone());
    }

    @Test
    void deveProtegerDocumentoAntesDeSalvar() {

        ClienteRequest request = new ClienteRequest(
                "Maria Silva",
                "maria@email.com",
                "98765432100",
                "27888888888"
        );

        when(clienteRepository.findAll()).thenReturn(List.of());

        when(inputSanitizer.sanitize(any(String.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(dataProtectionService.protect("98765432100"))
                .thenReturn("DOCUMENTO_PROTEGIDO");

        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(dataProtectionService.reveal("DOCUMENTO_PROTEGIDO"))
                .thenReturn("98765432100");

        clienteService.criar(request);

        ArgumentCaptor<Cliente> captor =
                ArgumentCaptor.forClass(Cliente.class);

        verify(clienteRepository).save(captor.capture());

        Cliente clienteSalvo = captor.getValue();

        assertEquals("DOCUMENTO_PROTEGIDO",
                clienteSalvo.getDocumento());

        verify(dataProtectionService)
                .protect("98765432100");
    }

    @Test
    void deveBuscarClienteExistente() {

        Cliente cliente = new Cliente();
        cliente.setId(10L);
        cliente.setNome("Pedro");
        cliente.setEmail("pedro@email.com");

        when(clienteRepository.findById(10L))
                .thenReturn(Optional.of(cliente));

        Cliente resultado = clienteService.buscar(10L);

        assertNotNull(resultado);
        assertEquals(10L, resultado.getId());
        assertEquals("Pedro", resultado.getNome());
        assertEquals("pedro@email.com", resultado.getEmail());

        verify(clienteRepository).findById(10L);
    }

    @Test
    void deveLancarExcecaoQuandoClienteNaoExistir() {

        when(clienteRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> clienteService.buscar(999L)
        );

        verify(clienteRepository).findById(999L);
    }

    @Test
    void deveListarClientes() {

        Cliente cliente1 = new Cliente();
        cliente1.setId(1L);
        cliente1.setNome("João");
        cliente1.setEmail("joao@email.com");
        cliente1.setDocumento("DOC1");
        cliente1.setTelefone("27999999999");

        Cliente cliente2 = new Cliente();
        cliente2.setId(2L);
        cliente2.setNome("Maria");
        cliente2.setEmail("maria@email.com");
        cliente2.setDocumento("DOC2");
        cliente2.setTelefone("27888888888");

        when(clienteRepository.findAll())
                .thenReturn(List.of(cliente1, cliente2));

        when(dataProtectionService.reveal("DOC1"))
                .thenReturn("11111111111");

        when(dataProtectionService.reveal("DOC2"))
                .thenReturn("22222222222");

        List<ClienteResponse> resultado =
                clienteService.listar();

        assertEquals(2, resultado.size());

        assertEquals("João", resultado.get(0).nome());
        assertEquals("Maria", resultado.get(1).nome());

        assertEquals("11111111111",
                resultado.get(0).documento());

        assertEquals("22222222222",
                resultado.get(1).documento());

        verify(clienteRepository).findAll();
        verify(dataProtectionService).reveal("DOC1");
        verify(dataProtectionService).reveal("DOC2");
    }
}