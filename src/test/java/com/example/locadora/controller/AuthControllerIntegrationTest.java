package com.example.locadora.controller;

import com.example.locadora.dto.LoginRequest;
import com.example.locadora.dto.LoginResponse;
import com.example.locadora.dto.UsuarioRequest;
import com.example.locadora.dto.UsuarioResponse;
import com.example.locadora.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @BeforeEach
    void limparBanco() {
        usuarioRepository.deleteAll();
    }

    @Test
    void deveCriarUsuarioERealizarLogin() throws Exception {

        UsuarioRequest usuarioRequest = new UsuarioRequest(
                "teste.integracao",
                "Senha123",
                "Usuário Integração",
                "ATENDENTE",
                "teste.integracao@email.com"
        );

        String usuarioJson = objectMapper.writeValueAsString(usuarioRequest);

        String usuarioResponseJson = mockMvc.perform(
                post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(usuarioJson))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UsuarioResponse usuarioResponse =
                objectMapper.readValue(usuarioResponseJson, UsuarioResponse.class);

        assertNotNull(usuarioResponse);

        LoginRequest loginRequest = new LoginRequest(
                "teste.integracao",
                "Senha123"
        );

        String loginJson = objectMapper.writeValueAsString(loginRequest);

        String loginResponseJson = mockMvc.perform(
                post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        LoginResponse loginResponse =
                objectMapper.readValue(loginResponseJson, LoginResponse.class);

        assertNotNull(loginResponse);
        assertNotNull(loginResponse.token());
        assertTrue(!loginResponse.token().isBlank());
    }
}