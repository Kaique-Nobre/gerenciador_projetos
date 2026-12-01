package com.dev.gerenciador_projetos.user.controller;


import com.dev.gerenciador_projetos.user.dto.LoginRequestDTO;
import com.dev.gerenciador_projetos.user.dto.LoginResponseDTO;
import com.dev.gerenciador_projetos.user.dto.RegisterRequestDTO;
import com.dev.gerenciador_projetos.user.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @PostMapping("/register")
    public ResponseEntity<Void> register(@RequestBody @Valid RegisterRequestDTO requestDTO) {
        service.register(requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public LoginResponseDTO login(@RequestBody @Valid LoginRequestDTO requestDTO) {
        return service.login(requestDTO);
    }
}
