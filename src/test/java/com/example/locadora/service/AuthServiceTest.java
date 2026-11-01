package com.example.locadora.service;

import com.example.locadora.config.AppSecurityProperties;
import com.example.locadora.dto.LoginRequest;
import com.example.locadora.dto.LoginResponse;
import com.example.locadora.entity.RoleType;
import com.example.locadora.entity.Usuario;
import com.example.locadora.exception.BusinessException;
import com.example.locadora.repository.UsuarioRepository;
import com.example.locadora.security.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    private AppSecurityProperties securityProperties;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        securityProperties = new AppSecurityProperties();

        authService = new AuthService(
                usuarioRepository,
                passwordEncoder,
                tokenService,
                securityProperties
        );
    }

    @Test
    void deveRealizarLoginComCredenciaisValidas() {

        Usuario usuario = criarUsuario();

        LoginRequest request =
                new LoginRequest("admin", "123456");

        when(usuarioRepository.findByUsername("admin"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "123456",
                "senha-cifrada"))
                .thenReturn(true);

        when(tokenService.emitToken(usuario))
                .thenReturn("TOKEN-VALIDO");

        LoginResponse response =
                authService.login(request);

        assertNotNull(response);
        assertEquals("TOKEN-VALIDO", response.token());
        assertEquals("ADMIN", response.role());
        assertEquals("SECURE", response.mode());

        verify(usuarioRepository)
                .findByUsername("admin");

        verify(passwordEncoder)
                .matches("123456", "senha-cifrada");

        verify(tokenService)
                .emitToken(usuario);
    }

    @Test
    void deveRejeitarUsuarioInexistente() {

        LoginRequest request =
                new LoginRequest("inexistente", "123456");

        when(usuarioRepository.findByUsername("inexistente"))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> authService.login(request)
        );

        verify(usuarioRepository)
                .findByUsername("inexistente");

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());

        verify(tokenService, never())
                .emitToken(any());
    }

    @Test
    void deveRejeitarSenhaIncorreta() {

        Usuario usuario = criarUsuario();

        LoginRequest request =
                new LoginRequest("admin", "senha-errada");

        when(usuarioRepository.findByUsername("admin"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "senha-errada",
                "senha-cifrada"))
                .thenReturn(false);

        assertThrows(
                BusinessException.class,
                () -> authService.login(request)
        );

        verify(passwordEncoder)
                .matches("senha-errada", "senha-cifrada");

        verify(tokenService, never())
                .emitToken(any());
    }

    @Test
    void deveGerarTokenAposLoginValido() {

        Usuario usuario = criarUsuario();

        LoginRequest request =
                new LoginRequest("admin", "123456");

        when(usuarioRepository.findByUsername("admin"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "123456",
                "senha-cifrada"))
                .thenReturn(true);

        when(tokenService.emitToken(usuario))
                .thenReturn("TOKEN-GERADO");

        LoginResponse response =
                authService.login(request);

        assertEquals("TOKEN-GERADO", response.token());

        verify(tokenService, times(1))
                .emitToken(usuario);
    }

    @Test
    void deveRetornarRoleEModoCorretos() {

        Usuario usuario = criarUsuario();
        usuario.setRole(RoleType.ATENDENTE);

        LoginRequest request =
                new LoginRequest("atendente", "123456");

        when(usuarioRepository.findByUsername("atendente"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "123456",
                "senha-cifrada"))
                .thenReturn(true);

        when(tokenService.emitToken(usuario))
                .thenReturn("TOKEN-ATENDENTE");

        LoginResponse response =
                authService.login(request);

        assertEquals("TOKEN-ATENDENTE", response.token());
        assertEquals("ATENDENTE", response.role());
        assertEquals("SECURE", response.mode());
    }

    private Usuario criarUsuario() {

        Usuario usuario = new Usuario();

        usuario.setId(1L);
        usuario.setUsername("admin");
        usuario.setSenha("senha-cifrada");
        usuario.setNome("Administrador");
        usuario.setRole(RoleType.ADMIN);
        usuario.setEmail("admin@email.com");

        return usuario;
    }
}