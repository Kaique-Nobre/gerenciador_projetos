package com.dev.gerenciador_projetos.service;

import com.dev.gerenciador_projetos.exception.BadCredentialsException;
import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.security.AuthenticatedUser;
import com.dev.gerenciador_projetos.security.JwtService;
import com.dev.gerenciador_projetos.user.dto.LoginRequestDTO;
import com.dev.gerenciador_projetos.user.dto.LoginResponseDTO;
import com.dev.gerenciador_projetos.user.dto.RegisterRequestDTO;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
import com.dev.gerenciador_projetos.user.service.UserService;
import com.dev.gerenciador_projetos.util.RegisterCreator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import static com.dev.gerenciador_projetos.util.RegisterCreator.createRegisterDTO;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private UserService userService;

    @Test
    void register_ShouldSaveUser_WhenSuccessfully() throws Exception {
        RegisterRequestDTO request = createRegisterDTO();

        User user = User.create("user@email.com", "password123");

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("senha-hasheada");
        when(userRepository.save(any(User.class))).thenReturn(user);

        userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();
        assertEquals(request.email(), savedUser.getEmail());
        assertEquals("senha-hasheada", savedUser.getPasswordHash());
    }

    @Test
    void register_ShouldThrowException_WhenEmailAlreadyExists() throws Exception {
        RegisterRequestDTO request = createRegisterDTO();

        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        assertThrows(ConflictException.class, () -> userService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_ShouldReturnTokens_WhenSuccessfully() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO("user@email.com", "password123");

        User user = User.create("user@email.com", "password123");
        AuthenticatedUser authenticatedUser = AuthenticatedUser.from(user);

        Authentication authentication = mock(Authentication.class);

        when(authenticationManager
                .authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);

        when(authentication.getPrincipal()).thenReturn(authenticatedUser);

        when(jwtService.generateAccessToken(any(AuthenticatedUser.class))).thenReturn("access-token");
        when(jwtService.generateRefreshToken(any(AuthenticatedUser.class))).thenReturn("refresh-token");

        LoginResponseDTO tokens = userService.login(request);

        assertNotNull(tokens);
        assertEquals("access-token", tokens.accessToken());
        assertEquals("refresh-token", tokens.refreshToken());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateAccessToken(any(AuthenticatedUser.class));
        verify(jwtService).generateRefreshToken(any(AuthenticatedUser.class));
    }

    @Test
    void login_ShouldThrowBadCredentials_WhenCredentialsAreIncorrect() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO("wrong@email.com", "senha-errada");

        when(authenticationManager
                .authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(BadCredentialsException.class);

        assertThrows(BadCredentialsException.class, () -> userService.login(request));

        verify(jwtService, never()).generateAccessToken(any(AuthenticatedUser.class));
        verify(jwtService, never()).generateRefreshToken(any(AuthenticatedUser.class));
    }
}
