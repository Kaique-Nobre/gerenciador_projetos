package com.dev.gerenciador_projetos.user.dto;

public record LoginResponseDTO(
        String accessToken,
        String refreshToken
) {
}
