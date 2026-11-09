package com.dev.gerenciador_projetos.util;

import com.dev.gerenciador_projetos.user.dto.RegisterRequestDTO;

public class RegisterCreator {
    public static RegisterRequestDTO createRegisterDTO() {
        return new RegisterRequestDTO( "user@email.com", "password123");
    }
}
