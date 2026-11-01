package com.dev.gerenciador_projetos.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends BusinessException {
    public BadRequestException(String message) {
        super(
                "Bad Request",
                message,
                HttpStatus.BAD_REQUEST
        );
    }
}
