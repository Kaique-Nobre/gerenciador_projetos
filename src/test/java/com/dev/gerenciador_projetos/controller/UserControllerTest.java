package com.dev.gerenciador_projetos.controller;

import com.dev.gerenciador_projetos.exception.BadCredentialsException;
import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.exception.GlobalHandlerException;
import com.dev.gerenciador_projetos.user.controller.UserController;
import com.dev.gerenciador_projetos.user.dto.LoginRequestDTO;
import com.dev.gerenciador_projetos.user.dto.LoginResponseDTO;
import com.dev.gerenciador_projetos.user.dto.RegisterRequestDTO;
import com.dev.gerenciador_projetos.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;


import static com.dev.gerenciador_projetos.util.RegisterCreator.createRegisterDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)

public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    void register_ShouldSaveUser_WhenSuccessfully()  throws Exception {
        RegisterRequestDTO request = createRegisterDTO();

        doNothing().when(userService).register(request);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void register_ShouldReturnConflict_WhenEmailAlreadyRegistered() throws Exception {
        RegisterRequestDTO request = createRegisterDTO();

        doThrow(new ConflictException("Email already registered")).when(userService).register(request);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already registered"));;
    }

    @Test
    void register_ShouldReturnBadRequest_WhenCadastroIsInvalid() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO("", "");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        verify(userService, never()).register(any(RegisterRequestDTO.class));
    }

    @Test
    void login_ShouldReturnToken_WhenSuccessfully()  throws Exception {
        LoginRequestDTO request = new LoginRequestDTO("user@email.com", "password123");
        LoginResponseDTO response = new LoginResponseDTO("jwt-accessToken", "jwt-refreshToken");

        when(userService.login(any(LoginRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-accessToken"))
                .andExpect(jsonPath("$.refreshToken").value("jwt-refreshToken"));
        verify(userService).login(any(LoginRequestDTO.class));
    }

    @Test
    void login_ShouldReturnUnauthorized_WhenCredentialsAreInvalid() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO("wrong@email.com", "wrong-password123");

        when(userService.login(any(LoginRequestDTO.class)))
                .thenThrow(new BadCredentialsException("Email or password are incorrect"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email or password are incorrect"));
    }

    @Test
    void login_ShouldReturnBadRequest_WhenCredentialsBlank() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO("", "");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        verify(userService, never()).login(any(LoginRequestDTO.class));
    }
}
