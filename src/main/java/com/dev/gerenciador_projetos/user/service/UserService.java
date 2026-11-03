package com.dev.gerenciador_projetos.user.service;

import com.dev.gerenciador_projetos.exception.ConflictException;
import com.dev.gerenciador_projetos.security.AuthenticatedUser;
import com.dev.gerenciador_projetos.security.JwtService;
import com.dev.gerenciador_projetos.user.dto.LoginRequestDTO;
import com.dev.gerenciador_projetos.user.dto.LoginResponseDTO;
import com.dev.gerenciador_projetos.user.dto.RegisterRequestDTO;
import com.dev.gerenciador_projetos.user.entity.User;
import com.dev.gerenciador_projetos.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequestDTO requestDTO) {
        if (repository.existsByEmail(requestDTO.email())) {
            throw new ConflictException("Email " +requestDTO.email()+ " is already registered");
        }

        String encodedPassword = passwordEncoder.encode(requestDTO.password());

        User user = User.create(requestDTO.email(), encodedPassword);

        repository.save(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public LoginResponseDTO login(LoginRequestDTO request) {
        try {
            Authentication authentication = authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));

            AuthenticatedUser authenticatedUser = (AuthenticatedUser) authentication.getPrincipal();

            String accessToken = jwtService.generateAccessToken(authenticatedUser);
            String refreshToken = jwtService.generateRefreshToken(authenticatedUser);

            return new LoginResponseDTO(accessToken, refreshToken);
        } catch (AuthenticationException e) {
            throw new BadCredentialsException("Email or password are incorrect");
        }
    }
}
