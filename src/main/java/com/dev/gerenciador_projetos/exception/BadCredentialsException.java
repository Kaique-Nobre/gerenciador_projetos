package com.dev.gerenciador_projetos.exception;


import org.springframework.http.HttpStatus;

public class BadCredentialsException extends BusinessException {
    public BadCredentialsException(String message) {
        super(
                "Bad Credentials",
                message,
                HttpStatus.UNAUTHORIZED
        );
    }
}
